package pwr.checkers.network;

import pwr.checkers.game.Game;
import pwr.checkers.game.MoveResult;
import pwr.checkers.model.PieceColor;
import pwr.checkers.network.Protocol.MessageType;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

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
            Socket whiteSocket = serverSocket.accept();
            whitePlayer = new ClientHandler(whiteSocket, PieceColor.WHITE, this);
            Thread whiteThread = new Thread(whitePlayer, "white-player");
            whiteThread.start();
            whitePlayer.send(Protocol.format(MessageType.WAIT));

            Socket blackSocket = serverSocket.accept();
            blackPlayer = new ClientHandler(blackSocket, PieceColor.BLACK, this);
            Thread blackThread = new Thread(blackPlayer, "black-player");
            blackThread.start();

            closeServerSocket();
            startGame();

            whiteThread.join();
            blackThread.join();
        } catch (IOException e) {
            if (running) {
                throw e;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private synchronized void startGame() {
        gameStarted = true;
        whitePlayer.send(Protocol.format(MessageType.START, PieceColor.WHITE));
        blackPlayer.send(Protocol.format(MessageType.START, PieceColor.BLACK));
        broadcastState();
    }

    synchronized void handleMove(ClientHandler sender, String rawMove) {
        if (!gameStarted || gameEnded) {
            sender.send(Protocol.format(MessageType.ERROR, "Game is not active"));
            return;
        }

        String move = Protocol.normalizeMove(rawMove);
        MoveResult result = game.processMove(sender.getColor(), move);
        if (!result.valid()) {
            sender.send(Protocol.format(MessageType.ERROR, result.message()));
            return;
        }

        sender.send(Protocol.format(MessageType.MOVE_OK));
        broadcastState();
    }

    synchronized void handleResign(ClientHandler sender) {
        if (!gameStarted || gameEnded) {
            return;
        }
        gameEnded = true;
        PieceColor winner = sender.getColor().opposite();
        broadcast(Protocol.format(MessageType.GAME_OVER, sender.getColor() + " resigned. Winner: " + winner));
    }

    synchronized void handleDisconnect(ClientHandler sender) {
        if (gameEnded || !gameStarted) {
            return;
        }
        gameEnded = true;
        ClientHandler other = sender == whitePlayer ? blackPlayer : whitePlayer;
        if (other != null && other.isConnected()) {
            other.send(Protocol.format(MessageType.GAME_OVER, "Opponent disconnected"));
        }
    }

    private void broadcastState() {
        broadcast(Protocol.format(MessageType.BOARD, game.serializeBoard()));
        broadcast(Protocol.format(MessageType.TURN, game.getCurrentTurn()));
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

    private void closeServerSocket() {
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
            }
        }
    }

    public static void main(String[] args) {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;
        System.out.println("Checkers server listening on port " + port);
        try {
            new CheckersServer(port).start();
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        }
    }
}
