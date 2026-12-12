package pwr.checkers.client;

import pwr.checkers.model.PieceColor;
import pwr.checkers.network.CheckersServer;
import pwr.checkers.network.Protocol;
import pwr.checkers.network.Protocol.Message;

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

    public CheckersClient(GameView view) {
        this("localhost", CheckersServer.DEFAULT_PORT, view);
    }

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

        Thread listenerThread = new Thread(this::listenLoop, "client-listener");
        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    public void readCommands(InputStream input) {
        Scanner scanner = new Scanner(input, StandardCharsets.UTF_8);
        while (running && !gameOver && scanner.hasNextLine()) {
            String line = scanner.nextLine();
            if (!running || gameOver) {
                break;
            }
            if (!handleUserInput(line)) {
                break;
            }
        }
    }

    public boolean handleUserInput(String input) {
        if (input == null) {
            return true;
        }
        String trimmed = input.trim();
        if (trimmed.isEmpty()) {
            return true;
        }
        if ("quit".equalsIgnoreCase(trimmed) || "exit".equalsIgnoreCase(trimmed)) {
            close();
            return false;
        }
        if ("resign".equalsIgnoreCase(trimmed)) {
            sendResign();
            return true;
        }
        sendMove(trimmed);
        return true;
    }

    public void sendMove(String rawMoveNotation) {
        if (!running || gameOver) {
            return;
        }
        String normalized = Protocol.normalizeMoveNotation(rawMoveNotation);
        if (!Protocol.isValidMoveNotation(normalized)) {
            view.showError("Invalid move format. Use e.g. A3-B4");
            return;
        }
        sendLine(Protocol.formatMove(normalized));
    }

    public void sendResign() {
        if (running && !gameOver) {
            sendLine(Protocol.formatResign());
        }
    }

    private synchronized void sendLine(String line) {
        if (out != null && running) {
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
            // Connection closed locally or by server.
        } finally {
            if (running && !gameOver) {
                view.showError("Disconnected from server.");
            }
            running = false;
            closeSocket();
        }
    }

    private void handleServerLine(String line) {
        Message message;
        try {
            message = Protocol.parse(line);
        } catch (IllegalArgumentException e) {
            view.showError("Invalid server message: " + e.getMessage());
            return;
        }

        switch (message.type()) {
            case WAIT -> view.showWaiting();
            case START -> {
                myColor = message.asColor();
                view.showStart(myColor);
            }
            case BOARD -> view.showBoard(message.data());
            case TURN -> {
                PieceColor turn = message.asColor();
                view.showTurn(turn, turn == myColor);
            }
            case MOVE_OK -> view.showMoveOk();
            case ERROR -> view.showError(message.data());
            case GAME_OVER -> {
                gameOver = true;
                running = false;
                view.showGameOver(message.data());
            }
            default -> view.showError("Unsupported message: " + message.type());
        }
    }

    @Override
    public void close() {
        if (running) {
            sendLine(Protocol.formatQuit());
        }
        running = false;
        closeSocket();
    }

    private void closeSocket() {
        if (socket != null && !socket.isClosed()) {
            try {
                socket.close();
            } catch (IOException ignored) {
                // Socket already closed.
            }
        }
    }

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = CheckersServer.DEFAULT_PORT;
        if (args.length > 1) {
            try {
                port = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                System.err.println("Invalid port, using default " + CheckersServer.DEFAULT_PORT);
            }
        }

        GameView view = new ConsoleView();
        try (CheckersClient client = new CheckersClient(host, port, view)) {
            client.connect();
            client.readCommands(System.in);
        } catch (IOException e) {
            view.showError("Could not connect to server: " + e.getMessage());
        }
    }
}
