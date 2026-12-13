package pwr.checkers.network;

import pwr.checkers.model.PieceColor;
import pwr.checkers.network.Protocol.Message;
import pwr.checkers.network.Protocol.MessageType;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Handles TCP communication with a single connected player.
 */
public class ClientHandler implements Runnable {
    private final Socket socket;
    private final PieceColor color;
    private final CheckersServer server;
    private final BufferedReader in;
    private final PrintWriter out;
    private volatile boolean connected = true;

    public ClientHandler(Socket socket, PieceColor color, CheckersServer server) throws IOException {
        this.socket = socket;
        this.color = color;
        this.server = server;
        this.in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        this.out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
    }

    public PieceColor getColor() {
        return color;
    }

    public boolean isConnected() {
        return connected && !socket.isClosed();
    }

    public synchronized void send(String message) {
        if (isConnected()) {
            out.println(message);
        }
    }

    @Override
    public void run() {
        try {
            String line;
            while (connected && (line = in.readLine()) != null) {
                Message msg;
                try {
                    msg = Protocol.parse(line);
                } catch (IllegalArgumentException e) {
                    send(Protocol.format(MessageType.ERROR, e.getMessage()));
                    continue;
                }

                switch (msg.type()) {
                    case MOVE -> server.handleMove(this, msg.data());
                    case RESIGN -> server.handleResign(this);
                    case QUIT -> {
                        return;
                    }
                    default -> send(Protocol.format(MessageType.ERROR, "Unexpected command: " + msg.type()));
                }
            }
        } catch (IOException ignored) {
            // Connection closed.
        } finally {
            close();
            server.handleDisconnect(this);
        }
    }

    public void close() {
        connected = false;
        try {
            socket.close();
        } catch (IOException ignored) {
        }
    }
}
