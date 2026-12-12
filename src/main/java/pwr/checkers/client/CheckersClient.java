package pwr.checkers.client;

import pwr.checkers.model.PieceColor;
import pwr.checkers.network.CheckersServer;
import pwr.checkers.network.Protocol;
import pwr.checkers.network.Protocol.Message;
import pwr.checkers.network.Protocol.MessageType;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/**
 * TCP network client that communicates with {@link CheckersServer} and updates a {@link GameView}.
 */
public class CheckersClient implements AutoCloseable {
    private final String host;
    private final int port;
    private final GameView view;

    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private volatile boolean running;
    private volatile boolean gameOver;
    private volatile PieceColor myColor;

    public CheckersClient(String host, int port, GameView view) {
        this.host = host;
        this.port = port;
        this.view = view;
    }

    public PieceColor getMyColor() {
        return myColor;
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isGameOver() {
        return gameOver;
    }

    public void connect() throws IOException {
        socket = new Socket(host, port);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
        running = true;

        Thread listener = new Thread(this::listenLoop, "client-listener");
        listener.setDaemon(true);
        listener.start();
    }

    public void readCommands(InputStream input) {
        Scanner scanner = new Scanner(input, StandardCharsets.UTF_8);
        while (running && !gameOver && scanner.hasNextLine()) {
            if (!handleUserInput(scanner.nextLine())) {
                break;
            }
        }
    }

    public boolean handleUserInput(String input) {
        if (input == null) {
            return true;
        }
        String text = input.trim();
        if (text.isEmpty()) {
            return true;
        }
        if ("quit".equalsIgnoreCase(text) || "exit".equalsIgnoreCase(text)) {
            close();
            return false;
        }
        if ("resign".equalsIgnoreCase(text)) {
            send(Protocol.format(MessageType.RESIGN));
            return true;
        }
        sendMove(text);
        return true;
    }

    public void sendMove(String rawMove) {
        String move = Protocol.normalizeMove(rawMove);
        if (!move.isEmpty()) {
            send(Protocol.format(MessageType.MOVE, move));
        }
    }

    private synchronized void send(String line) {
        if (out != null && running && !gameOver) {
            out.println(line);
        }
    }

    private void listenLoop() {
        try {
            String line;
            while (running && (line = in.readLine()) != null) {
                handleServerLine(line);
            }
        } catch (IOException ignored) {
        } finally {
            if (running && !gameOver) {
                view.showError("Disconnected from server.");
            }
            running = false;
        }
    }

    private void handleServerLine(String line) {
        Message msg;
        try {
            msg = Protocol.parse(line);
        } catch (IllegalArgumentException e) {
            view.showError(e.getMessage());
            return;
        }

        switch (msg.type()) {
            case WAIT -> view.showWaiting();
            case START -> {
                myColor = msg.asColor();
                view.showStart(myColor);
            }
            case BOARD -> view.showBoard(msg.data());
            case TURN -> {
                PieceColor turn = msg.asColor();
                view.showTurn(turn, turn == myColor);
            }
            case MOVE_OK -> view.showMoveOk();
            case ERROR -> view.showError(msg.data());
            case GAME_OVER -> {
                gameOver = true;
                running = false;
                view.showGameOver(msg.data());
            }
            default -> view.showError("Unsupported message: " + msg.type());
        }
    }

    @Override
    public void close() {
        if (running) {
            send(Protocol.format(MessageType.QUIT));
        }
        running = false;
        if (socket != null && !socket.isClosed()) {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : CheckersServer.DEFAULT_PORT;

        GameView view = new ConsoleView();
        try (CheckersClient client = new CheckersClient(host, port, view)) {
            client.connect();
            client.readCommands(System.in);
        } catch (IOException e) {
            view.showError("Could not connect: " + e.getMessage());
        }
    }
}
