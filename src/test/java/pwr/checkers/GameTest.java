package pwr.checkers;

import org.junit.jupiter.api.Test;
import pwr.checkers.game.Game;
import pwr.checkers.game.MoveResult;
import pwr.checkers.model.Board;
import pwr.checkers.model.Piece;
import pwr.checkers.model.PieceColor;
import pwr.checkers.model.Position;

import static org.junit.jupiter.api.Assertions.*;

class GameTest {

    @Test
    void whiteShouldStartAndTurnsShouldAlternate() {
        Game game = new Game();
        assertEquals(PieceColor.WHITE, game.getCurrentTurn());

        MoveResult wrongTurn = game.processMove(PieceColor.BLACK, "B6-A5");
        assertFalse(wrongTurn.valid());
        assertEquals(PieceColor.WHITE, game.getCurrentTurn());

        MoveResult whiteMove = game.processMove(PieceColor.WHITE, "A3-B4");
        assertTrue(whiteMove.valid());
        assertEquals(PieceColor.BLACK, game.getCurrentTurn());

        MoveResult blackMove = game.processMove(PieceColor.BLACK, "B6-A5");
        assertTrue(blackMove.valid());
        assertEquals(PieceColor.WHITE, game.getCurrentTurn());
    }

    @Test
    void captureShouldRemoveOpponentPieceFromBoard() {
        Board board = Board.empty();
        board.setPiece(Position.fromNotation("C3"), new Piece(PieceColor.WHITE));
        board.setPiece(Position.fromNotation("D4"), new Piece(PieceColor.BLACK));

        Game game = new Game(board);
        MoveResult result = game.processMove(PieceColor.WHITE, "C3-E5");

        assertTrue(result.valid());
        assertNull(board.getPiece(Position.fromNotation("C3")));
        assertNull(board.getPiece(Position.fromNotation("D4")));
        assertNotNull(board.getPiece(Position.fromNotation("E5")));
        assertEquals(PieceColor.BLACK, game.getCurrentTurn());
    }

    @Test
    void invalidMoveFormatShouldReturnErrorWithoutChangingTurn() {
        Game game = new Game();

        assertFalse(game.processMove(PieceColor.WHITE, "").valid());
        assertFalse(game.processMove(PieceColor.WHITE, "Z9-A1").valid());
        assertFalse(game.processMove(PieceColor.WHITE, "A3B4").valid());
        assertEquals(PieceColor.WHITE, game.getCurrentTurn());
    }
}