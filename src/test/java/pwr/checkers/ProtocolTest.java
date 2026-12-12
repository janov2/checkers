package pwr.checkers;

import org.junit.jupiter.api.Test;
import pwr.checkers.model.PieceColor;
import pwr.checkers.network.Protocol;
import pwr.checkers.network.Protocol.Message;
import pwr.checkers.network.Protocol.MessageType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProtocolTest {
    private static final String SAMPLE_BOARD =
            ".b.b.b.b"
                    + "b.b.b.b."
                    + ".b.b.b.b"
                    + "........"
                    + "........"
                    + "w.w.w.w."
                    + ".w.w.w.w"
                    + "w.w.w.w.";

    @Test
    void formatsAndParsesControlMessagesWithoutPayload() {
        assertEquals("WAIT", Protocol.formatWait());
        assertEquals("RESIGN", Protocol.formatResign());
        assertEquals("QUIT", Protocol.formatQuit());
        assertEquals("MOVE_OK", Protocol.formatMoveOk());

        assertEquals(new Message(MessageType.WAIT, ""), Protocol.parse("WAIT"));
        assertEquals(new Message(MessageType.RESIGN, ""), Protocol.parse("  RESIGN  "));
        assertEquals(new Message(MessageType.QUIT, ""), Protocol.parse("QUIT"));
        assertEquals(new Message(MessageType.MOVE_OK, ""), Protocol.parse("MOVE_OK"));
    }

    @Test
    void formatsAndParsesStartAndTurnWithColor() {
        String startLine = Protocol.formatStart(PieceColor.WHITE);
        String turnLine = Protocol.formatTurn(PieceColor.BLACK);

        assertEquals("START WHITE", startLine);
        assertEquals("TURN BLACK", turnLine);

        Message startMessage = Protocol.parse(startLine);
        assertEquals(MessageType.START, startMessage.type());
        assertEquals(PieceColor.WHITE, startMessage.asColor());

        Message turnMessage = Protocol.parse(turnLine);
        assertEquals(MessageType.TURN, turnMessage.type());
        assertEquals(PieceColor.BLACK, turnMessage.asColor());
    }

    @Test
    void formatsAndParsesBoardMessage() {
        String boardLine = Protocol.formatBoard(SAMPLE_BOARD);
        assertEquals("BOARD " + SAMPLE_BOARD, boardLine);

        Message parsed = Protocol.parse(boardLine);
        assertEquals(MessageType.BOARD, parsed.type());
        assertEquals(SAMPLE_BOARD, parsed.payload());
    }

    @Test
    void normalizesAndFormatsMoveNotation() {
        assertEquals("A3-B4", Protocol.normalizeMoveNotation(" a3 - b4 "));
        assertEquals("A3-C5-E3", Protocol.normalizeMoveNotation("a3-c5-e3"));
        assertTrue(Protocol.isValidMoveNotation("A3-B4"));
        assertTrue(Protocol.isValidMoveNotation("H8-G7-F6"));
        assertFalse(Protocol.isValidMoveNotation("A9-B4"));
        assertFalse(Protocol.isValidMoveNotation("A3"));

        String moveLine = Protocol.formatMove(" a3 - b4 ");
        assertEquals("MOVE A3-B4", moveLine);
        assertEquals(new Message(MessageType.MOVE, "A3-B4"), Protocol.parse(moveLine));
    }

    @Test
    void sanitizesNewlinesInErrorAndGameOverMessages() {
        String errorLine = Protocol.formatError("Line 1\nLine 2\r\nLine 3");
        assertEquals("ERROR Line 1 Line 2 Line 3", errorLine);
        assertEquals(new Message(MessageType.ERROR, "Line 1 Line 2 Line 3"), Protocol.parse(errorLine));

        String gameOverLine = Protocol.formatGameOver("WHITE\nwon");
        assertEquals("GAME_OVER WHITE won", gameOverLine);
        assertEquals(new Message(MessageType.GAME_OVER, "WHITE won"), Protocol.parse(gameOverLine));
    }

    @Test
    void rejectsInvalidProtocolMessages() {
        assertThrows(IllegalArgumentException.class, () -> Protocol.parse(null));
        assertThrows(IllegalArgumentException.class, () -> Protocol.parse("   "));
        assertThrows(IllegalArgumentException.class, () -> Protocol.parse("UNKNOWN foo"));
        assertThrows(IllegalArgumentException.class, () -> Protocol.parse("MOVE"));
        assertThrows(IllegalArgumentException.class, () -> Protocol.parse("WAIT unexpected"));
        assertThrows(IllegalArgumentException.class, () -> Protocol.parse("START RED"));
        assertThrows(IllegalArgumentException.class, () -> Protocol.parse("TURN GREEN"));
        assertThrows(IllegalArgumentException.class, () -> Protocol.parse("BOARD too_short"));
        assertThrows(IllegalArgumentException.class, () -> Protocol.formatMove("Z9-B4"));
        assertThrows(IllegalArgumentException.class, () -> Protocol.formatError("  "));
    }

    @Test
    void asColorThrowsForNonColorMessages() {
        Message boardMessage = Protocol.parse("BOARD " + SAMPLE_BOARD);
        assertThrows(IllegalStateException.class, boardMessage::asColor);
    }
}
