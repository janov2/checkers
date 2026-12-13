package pwr.checkers;

import org.junit.jupiter.api.Test;
import pwr.checkers.model.PieceColor;
import pwr.checkers.network.Protocol;
import pwr.checkers.network.Protocol.Message;
import pwr.checkers.network.Protocol.MessageType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
    void formatsAndParsesControlMessages() {
        assertEquals("WAIT", Protocol.format(MessageType.WAIT));
        assertEquals("RESIGN", Protocol.format(MessageType.RESIGN));
        assertEquals("QUIT", Protocol.format(MessageType.QUIT));
        assertEquals("MOVE_OK", Protocol.format(MessageType.MOVE_OK));

        assertEquals(new Message(MessageType.WAIT, ""), Protocol.parse("WAIT"));
        assertEquals(new Message(MessageType.RESIGN, ""), Protocol.parse("  RESIGN  "));
        assertEquals(new Message(MessageType.QUIT, ""), Protocol.parse("QUIT"));
        assertEquals(new Message(MessageType.MOVE_OK, ""), Protocol.parse("MOVE_OK"));
    }

    @Test
    void formatsAndParsesColorAndBoardMessages() {
        String startLine = Protocol.format(MessageType.START, PieceColor.WHITE);
        String turnLine = Protocol.format(MessageType.TURN, PieceColor.BLACK);
        String boardLine = Protocol.format(MessageType.BOARD, SAMPLE_BOARD);

        assertEquals("START WHITE", startLine);
        assertEquals("TURN BLACK", turnLine);
        assertEquals("BOARD " + SAMPLE_BOARD, boardLine);

        assertEquals(PieceColor.WHITE, Protocol.parse(startLine).asColor());
        assertEquals(PieceColor.BLACK, Protocol.parse(turnLine).asColor());
        assertEquals(SAMPLE_BOARD, Protocol.parse(boardLine).data());
    }

    @Test
    void normalizesAndParsesMove() {
        assertEquals("A3-B4", Protocol.normalizeMove(" a3 - b4 "));
        assertEquals("A3-C5-E3", Protocol.normalizeMove("a3-c5-e3"));

        String moveLine = Protocol.format(MessageType.MOVE, "A3-B4");
        assertEquals("MOVE A3-B4", moveLine);
        assertEquals(new Message(MessageType.MOVE, "A3-B4"), Protocol.parse(moveLine));
    }

    @Test
    void rejectsInvalidMessages() {
        assertThrows(IllegalArgumentException.class, () -> Protocol.parse(null));
        assertThrows(IllegalArgumentException.class, () -> Protocol.parse("   "));
        assertThrows(IllegalArgumentException.class, () -> Protocol.parse("UNKNOWN foo"));
        assertThrows(IllegalArgumentException.class, () -> Protocol.parse("MOVE"));
        assertThrows(IllegalArgumentException.class, () -> Protocol.parse("WAIT unexpected"));
        assertThrows(IllegalArgumentException.class, () -> Protocol.parse("START RED"));
        assertThrows(IllegalArgumentException.class, () -> Protocol.parse("BOARD too_short"));
    }
}
