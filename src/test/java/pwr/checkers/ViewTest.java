package pwr.checkers;

import org.junit.jupiter.api.Test;
import pwr.checkers.client.ConsoleView;
import pwr.checkers.game.Game;
import pwr.checkers.model.PieceColor;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ViewTest {

    @Test
    void formatsInitialBoardWithCoordinates() {
        ConsoleView view = new ConsoleView();
        String formatted = view.formatBoard(new Game().serializeBoard());

        String nl = System.lineSeparator();
        String expected =
                "  A B C D E F G H" + nl
                        + "8   b   b   b   b 8" + nl
                        + "7 b   b   b   b   7" + nl
                        + "6   b   b   b   b 6" + nl
                        + "5 .   .   .   .   5" + nl
                        + "4   .   .   .   . 4" + nl
                        + "3 w   w   w   w   3" + nl
                        + "2   w   w   w   w 2" + nl
                        + "1 w   w   w   w   1" + nl
                        + "  A B C D E F G H" + nl;

        assertEquals(expected, formatted);
    }

    @Test
    void formatsKingsAndRejectsInvalidBoardLength() {
        ConsoleView view = new ConsoleView();
        String boardWithKings =
                ".B.b.b.b"
                        + "b.b.b.b."
                        + ".b.b.b.b"
                        + "........"
                        + "........"
                        + "w.w.w.w."
                        + ".w.w.w.w"
                        + "W.w.w.w.";

        String formatted = view.formatBoard(boardWithKings);
        assertTrue(formatted.contains("8   B   b   b   b 8"));
        assertTrue(formatted.contains("1 W   w   w   w   1"));

        assertThrows(IllegalArgumentException.class, () -> view.formatBoard("short"));
        assertThrows(IllegalArgumentException.class, () -> view.formatBoard(null));
    }

    @Test
    void printsStatusAndTurnMessages() {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        ConsoleView view = new ConsoleView(new PrintStream(buffer, true, StandardCharsets.UTF_8));

        view.showWaiting();
        view.showStart(PieceColor.WHITE);
        view.showTurn(PieceColor.WHITE, true);
        view.showMoveOk();
        view.showTurn(PieceColor.BLACK, false);
        view.showError("Not your turn");
        view.showGameOver("WHITE won");

        String output = buffer.toString(StandardCharsets.UTF_8);
        assertTrue(output.contains("Waiting for second player..."));
        assertTrue(output.contains("Your color: WHITE"));
        assertTrue(output.contains("Your turn (WHITE)"));
        assertTrue(output.contains("Move accepted."));
        assertTrue(output.contains("Opponent's turn (BLACK)"));
        assertTrue(output.contains("Error: Not your turn"));
        assertTrue(output.contains("Game over: WHITE won"));
    }
}
