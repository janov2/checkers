package pwr.checkers;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import pwr.checkers.client.CheckersClient;
import pwr.checkers.client.GameView;
import pwr.checkers.model.PieceColor;
import pwr.checkers.network.CheckersServer;

import java.io.IOException;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClientTest {
    private CheckersServer server;

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop();
        }
    }

    @Test
    void twoClientsConnectExchangeMovesAndResign() throws Exception {
        int port = startServer();

        TestView whiteView = new TestView();
        TestView blackView = new TestView();

        try (CheckersClient white = new CheckersClient("localhost", port, whiteView);
             CheckersClient black = new CheckersClient("localhost", port, blackView)) {

            white.connect();
            waitUntil(() -> whiteView.waiting);

            black.connect();
            waitUntil(() -> white.getMyColor() == PieceColor.WHITE
                    && black.getMyColor() == PieceColor.BLACK
                    && whiteView.myTurn
                    && blackView.currentTurn == PieceColor.WHITE);

            assertNotNull(whiteView.board);
            assertNotNull(blackView.board);
            assertFalse(blackView.myTurn);

            // Black tries to move out of turn.
            black.sendMove("A6-B5");
            waitUntil(() -> blackView.lastError != null);
            assertTrue(blackView.lastError.contains("WHITE"));

            // White makes a valid move.
            white.sendMove("a3-b4");
            waitUntil(() -> whiteView.moveOkCount == 1
                    && blackView.myTurn
                    && !whiteView.myTurn);
            assertEquals(PieceColor.BLACK, whiteView.currentTurn);

            // Black responds.
            black.sendMove("B6-A5");
            waitUntil(() -> blackView.moveOkCount == 1 && whiteView.myTurn);
            assertEquals(PieceColor.WHITE, blackView.currentTurn);

            // White resigns.
            assertTrue(white.handleUserInput("resign"));
            waitUntil(() -> white.isGameOver() && black.isGameOver());
            assertTrue(whiteView.gameOverReason.contains("WHITE resigned"));
            assertTrue(blackView.gameOverReason.contains("WHITE resigned"));
        }
    }

    @Test
    void rejectsBadMoveLocallyAndHandlesQuit() throws Exception {
        int port = startServer();

        TestView whiteView = new TestView();
        TestView blackView = new TestView();

        try (CheckersClient white = new CheckersClient("localhost", port, whiteView);
             CheckersClient black = new CheckersClient("localhost", port, blackView)) {

            white.connect();
            waitUntil(() -> whiteView.waiting);
            black.connect();
            waitUntil(() -> whiteView.myTurn && blackView.board != null);

            white.sendMove("Z9-B4");
            assertNotNull(whiteView.lastError);
            assertTrue(whiteView.lastError.contains("Invalid move format"));

            assertFalse(white.handleUserInput("quit"));
            assertFalse(white.isRunning());

            waitUntil(black::isGameOver);
            assertEquals("Opponent disconnected", blackView.gameOverReason);
        }
    }

    private int startServer() throws IOException {
        server = new CheckersServer(0);
        server.open();
        int port = server.getPort();
        Thread thread = new Thread(() -> {
            try {
                server.start();
            } catch (IOException ignored) {
                // Server stopped during teardown or game end.
            }
        }, "test-server");
        thread.setDaemon(true);
        thread.start();
        return port;
    }

    private void waitUntil(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 3000;
        while (!condition.getAsBoolean()) {
            if (System.currentTimeMillis() > deadline) {
                throw new AssertionError("Condition not met within timeout");
            }
            Thread.sleep(10);
        }
    }

    private static class TestView implements GameView {
        volatile boolean waiting;
        volatile PieceColor myColor;
        volatile String board;
        volatile PieceColor currentTurn;
        volatile boolean myTurn;
        volatile int moveOkCount;
        volatile String lastError;
        volatile String gameOverReason;

        @Override
        public void showWaiting() {
            waiting = true;
        }

        @Override
        public void showStart(PieceColor myColor) {
            this.myColor = myColor;
        }

        @Override
        public void showBoard(String board) {
            this.board = board;
        }

        @Override
        public void showTurn(PieceColor currentTurn, boolean myTurn) {
            this.currentTurn = currentTurn;
            this.myTurn = myTurn;
        }

        @Override
        public void showMoveOk() {
            moveOkCount++;
        }

        @Override
        public void showError(String message) {
            lastError = message;
        }

        @Override
        public void showGameOver(String reason) {
            gameOverReason = reason;
        }
    }
}
