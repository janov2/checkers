package pwr.checkers;

import org.junit.jupiter.api.Test;
import pwr.checkers.model.Board;
import pwr.checkers.model.Piece;
import pwr.checkers.model.PieceColor;
import pwr.checkers.model.Position;

import static org.junit.jupiter.api.Assertions.*;

class BoardTest {

    @Test
    void standardBoardShouldHave12WhiteAnd12BlackPiecesOnDarkFields() {
        Board board = Board.standard();
        int whiteCount = 0;
        int blackCount = 0;

        for (int row = 0; row < Board.SIZE; row++) {
            for (int col = 0; col < Board.SIZE; col++) {
                Position pos = new Position(row, col);
                Piece piece = board.getPiece(pos);
                if (piece != null) {
                    assertTrue(board.getField(pos).isDark(), "Piece must be placed on a dark field");
                    if (piece.getColor() == PieceColor.WHITE) {
                        whiteCount++;
                    } else {
                        blackCount++;
                    }
                }
            }
        }

        assertEquals(12, whiteCount);
        assertEquals(12, blackCount);
    }

    @Test
    void standardBoardSerializationShouldMatchExpectedLayout() {
        Board board = Board.standard();
        String expected = ".b.b.b.b"
                + "b.b.b.b."
                + ".b.b.b.b"
                + "........"
                + "........"
                + "w.w.w.w."
                + ".w.w.w.w"
                + "w.w.w.w.";

        assertEquals(expected, board.serialize());
    }

    @Test
    void emptyBoardShouldHaveNoPieces() {
        Board board = Board.empty();
        assertEquals(".".repeat(64), board.serialize());
    }

    @Test
    void moveAndRemovePieceShouldUpdateBoardState() {
        Board board = Board.empty();
        Position from = Position.fromNotation("A3");
        Position to = Position.fromNotation("B4");

        board.setPiece(from, new Piece(PieceColor.WHITE));
        board.movePiece(from, to);

        assertNull(board.getPiece(from));
        assertNotNull(board.getPiece(to));
        assertEquals(PieceColor.WHITE, board.getPiece(to).getColor());

        board.removePiece(to);
        assertNull(board.getPiece(to));
    }
}