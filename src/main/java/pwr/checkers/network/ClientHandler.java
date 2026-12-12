package pwr.checkers.network;

import pwr.checkers.model.PieceColor;
import pwr.checkers.network.Protocol.Message;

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
                if (!handleLine(line)) {
                    break;
                }
            }
        } catch (IOException ignored) {
            // Connection closed or reset by peer; handled in finally.
        } finally {
            close();
            server.handleDisconnect(this);
        }
    }

    private boolean handleLine(String line) {
        Message message;
        try {
            message = Protocol.parse(line);
        } catch (IllegalArgumentException e) {
            send(Protocol.formatError(e.getMessage()));
            return true;
        }

        switch (message.type()) {
            case MOVE -> server.handleMove(this, message.data());
            case RESIGN -> server.handleResign(this);
            case QUIT -> {
                return false;
            }
            default -> send(Protocol.formatError("Unexpected command: " + message.type()));
        }
        return true;
    }

    public void close() {
        connected = false;
        try {
            socket.close();
        } catch (IOException ignored) {
            // Socket already closed.
        }
    }
}
