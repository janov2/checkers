package pwr.checkers.network;

import pwr.checkers.game.Game;
import pwr.checkers.game.MoveResult;
import pwr.checkers.model.PieceColor;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * TCP server that pairs two players and delegates move validation to {@link Game}.
 */
public class CheckersServer {
    public static final int DEFAULT_PORT = 8888;

    private final int port;
    private final Game game;
    private ServerSocket serverSocket;
    private ClientHandler whitePlayer;
    private ClientHandler blackPlayer;
    private volatile boolean running;
    private boolean gameStarted;
    private boolean gameEnded;

    public CheckersServer(int port) {
        this(port, new Game());
    }

    public CheckersServer(int port, Game game) {
        this.port = port;
        this.game = game;
    }

    public synchronized void open() throws IOException {
        if (serverSocket == null) {
            serverSocket = new ServerSocket(port);
        }
    }

    public int getPort() {
        return serverSocket != null ? serverSocket.getLocalPort() : port;
    }

    public void start() throws IOException {
        open();
        running = true;

        try {
            waitForPlayers();
            rejectExtraConnections();
        } catch (IOException e) {
            if (running) {
                throw e;
            }
        }
    }

    private void waitForPlayers() throws IOException {
        while (running && !gameStarted) {
            Socket socket = serverSocket.accept();
            acceptPlayer(socket);
        }
    }

    private synchronized void acceptPlayer(Socket socket) throws IOException {
        if (whitePlayer == null || !whitePlayer.isConnected()) {
            whitePlayer = startHandler(socket, PieceColor.WHITE, "white-player");
            whitePlayer.send(Protocol.formatWait());
            return;
        }

        if (blackPlayer == null || !blackPlayer.isConnected()) {
            blackPlayer = startHandler(socket, PieceColor.BLACK, "black-player");
            startGame();
            return;
        }

        rejectSocket(socket, "Game is already full");
    }

    private ClientHandler startHandler(Socket socket, PieceColor color, String threadName) throws IOException {
        ClientHandler handler = new ClientHandler(socket, color, this);
        Thread thread = new Thread(handler, threadName);
        thread.setDaemon(true);
        thread.start();
        return handler;
    }

    private void rejectExtraConnections() throws IOException {
        while (running && !gameEnded) {
            Socket extra = serverSocket.accept();
            rejectSocket(extra, "Game is already full");
        }
    }

    private void rejectSocket(Socket socket, String reason) {
        try (socket;
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8)) {
            out.println(Protocol.formatError(reason));
        } catch (IOException ignored) {
            // Best-effort rejection message.
        }
    }

    private synchronized void startGame() {
        gameStarted = true;
        whitePlayer.send(Protocol.formatStart(PieceColor.WHITE));
        blackPlayer.send(Protocol.formatStart(PieceColor.BLACK));
        broadcastState();
    }

    synchronized void handleMove(ClientHandler sender, String rawMoveNotation) {
        if (!gameStarted || gameEnded) {
            sender.send(Protocol.formatError("Game is not active"));
            return;
        }

        String normalized = Protocol.normalizeMoveNotation(rawMoveNotation);
        if (!Protocol.isValidMoveNotation(normalized)) {
            sender.send(Protocol.formatError("Invalid move format. Use e.g. A3-B4"));
            return;
        }

        MoveResult result = game.processMove(sender.getColor(), normalized);
        if (!result.valid()) {
            sender.send(Protocol.formatError(result.message()));
            return;
        }

        sender.send(Protocol.formatMoveOk());
        broadcastState();
    }

    synchronized void handleResign(ClientHandler sender) {
        if (!gameStarted || gameEnded) {
            return;
        }
        PieceColor winner = sender.getColor().opposite();
        broadcast(Protocol.formatGameOver(sender.getColor() + " resigned. Winner: " + winner));
        endGame();
    }

    synchronized void handleDisconnect(ClientHandler sender) {
        if (gameEnded) {
            return;
        }
        if (!gameStarted) {
            if (sender == whitePlayer) {
                whitePlayer = null;
            }
            return;
        }

        ClientHandler other = sender == whitePlayer ? blackPlayer : whitePlayer;
        if (other != null && other.isConnected()) {
            other.send(Protocol.formatGameOver("Opponent disconnected"));
        }
        endGame();
    }

    private void endGame() {
        running = false;
        gameEnded = true;
        closeServerSocket();
    }

    private void closeServerSocket() {
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
                // Socket already closed.
            }
        }
    }

    private void broadcastState() {
        broadcast(Protocol.formatBoard(game.serializeBoard()));
        broadcast(Protocol.formatTurn(game.getCurrentTurn()));
    }

    private void broadcast(String message) {
        if (whitePlayer != null) {
            whitePlayer.send(message);
        }
        if (blackPlayer != null) {
            blackPlayer.send(message);
        }
    }

    public synchronized void stop() {
        running = false;
        gameEnded = true;
        if (whitePlayer != null) {
            whitePlayer.close();
        }
        if (blackPlayer != null) {
            blackPlayer.close();
        }
        closeServerSocket();
    }

    public static void main(String[] args) {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Invalid port number, using default " + DEFAULT_PORT);
            }
        }

        CheckersServer server = new CheckersServer(port);
        System.out.println("Checkers server listening on port " + port);
        try {
            server.start();
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        }
    }
}
