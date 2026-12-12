package pwr.checkers;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import pwr.checkers.network.CheckersServer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerTest {
    private CheckersServer server;

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop();
        }
    }

    @Test
    void pairsTwoPlayersValidatesTurnsAndNotifiesOnDisconnect() throws Exception {
        int port = startServer();

        try (TestSocket white = new TestSocket(port);
             TestSocket black = new TestSocket(port)) {

            assertEquals("WAIT", white.readLine());
            assertEquals("START WHITE", white.readLine());
            assertEquals("START BLACK", black.readLine());

            assertTrue(white.readLine().startsWith("BOARD "));
            assertEquals("TURN WHITE", white.readLine());
            assertTrue(black.readLine().startsWith("BOARD "));
            assertEquals("TURN WHITE", black.readLine());

            // Black cannot move on White's turn.
            black.send("MOVE A6-B5");
            assertTrue(black.readLine().startsWith("ERROR "));

            // White sends a move; turn passes to Black.
            white.send("MOVE A3-B4");
            assertEquals("MOVE_OK", white.readLine());
            assertTrue(white.readLine().startsWith("BOARD "));
            assertEquals("TURN BLACK", white.readLine());
            assertTrue(black.readLine().startsWith("BOARD "));
            assertEquals("TURN BLACK", black.readLine());

            // Third player is rejected when game is full.
            try (TestSocket extra = new TestSocket(port)) {
                assertEquals("ERROR Game is already full", extra.readLine());
            }

            // White quits -> Black gets GAME_OVER.
            white.send("QUIT");
            assertEquals("GAME_OVER Opponent disconnected", black.readLine());
        }
    }

    @Test
    void handlesResignAndInvalidMoveFormat() throws Exception {
        int port = startServer();

        try (TestSocket white = new TestSocket(port);
             TestSocket black = new TestSocket(port)) {

            assertEquals("WAIT", white.readLine());
            assertEquals("START WHITE", white.readLine());
            assertEquals("START BLACK", black.readLine());
            white.readLine();
            white.readLine();
            black.readLine();
            black.readLine();

            white.send("MOVE Z9-B4");
            assertTrue(white.readLine().startsWith("ERROR "));

            black.send("RESIGN");
            assertEquals("GAME_OVER BLACK resigned. Winner: WHITE", white.readLine());
            assertEquals("GAME_OVER BLACK resigned. Winner: WHITE", black.readLine());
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

    private static class TestSocket implements AutoCloseable {
        private final Socket socket;
        private final BufferedReader in;
        private final PrintWriter out;

        TestSocket(int port) throws IOException {
            this.socket = new Socket("localhost", port);
            this.socket.setSoTimeout(3000);
            this.in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            this.out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
        }

        void send(String line) {
            out.println(line);
        }

        String readLine() throws IOException {
            return in.readLine();
        }

        @Override
        public void close() throws IOException {
            socket.close();
        }
    }
}
