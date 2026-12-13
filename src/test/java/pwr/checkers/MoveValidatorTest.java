package pwr.checkers;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pwr.checkers.game.MoveResult;
import pwr.checkers.game.MoveValidator;
import pwr.checkers.model.Board;
import pwr.checkers.model.Move;
import pwr.checkers.model.Piece;
import pwr.checkers.model.PieceColor;
import pwr.checkers.model.Position;

import static org.junit.jupiter.api.Assertions.*;

class MoveValidatorTest {

    private Board board;
    private MoveValidator validator;

    @BeforeEach
    void setUp() {
        board = Board.empty();
        validator = new MoveValidator();
    }

    @Test
    void shouldAllowWhiteRegularMoveForward() {
        board.setPiece(Position.fromNotation("A3"), new Piece(PieceColor.WHITE));

        MoveResult result = validator.validate(board, PieceColor.WHITE, Move.parse("A3-B4"));
        assertTrue(result.valid());
    }

    @Test
    void shouldAllowBlackRegularMoveForward() {
        board.setPiece(Position.fromNotation("B6"), new Piece(PieceColor.BLACK));

        MoveResult result = validator.validate(board, PieceColor.BLACK, Move.parse("B6-A5"));
        assertTrue(result.valid());
    }

    @Test
    void shouldRejectRegularMoveBackward() {
        board.setPiece(Position.fromNotation("B4"), new Piece(PieceColor.WHITE));

        MoveResult result = validator.validate(board, PieceColor.WHITE, Move.parse("B4-A3"));
        assertFalse(result.valid());
    }

    @Test
    void shouldRejectMoveOntoLightField() {
        board.setPiece(Position.fromNotation("A3"), new Piece(PieceColor.WHITE));

        MoveResult result = validator.validate(board, PieceColor.WHITE, Move.parse("A3-A4"));
        assertFalse(result.valid());
    }

    @Test
    void shouldRejectMoveOntoOccupiedField() {
        board.setPiece(Position.fromNotation("A3"), new Piece(PieceColor.WHITE));
        board.setPiece(Position.fromNotation("B4"), new Piece(PieceColor.BLACK));

        MoveResult result = validator.validate(board, PieceColor.WHITE, Move.parse("A3-B4"));
        assertFalse(result.valid());
    }

    @Test
    void shouldAllowSingleCaptureForward() {
        board.setPiece(Position.fromNotation("C3"), new Piece(PieceColor.WHITE));
        board.setPiece(Position.fromNotation("D4"), new Piece(PieceColor.BLACK));

        MoveResult result = validator.validate(board, PieceColor.WHITE, Move.parse("C3-E5"));
        assertTrue(result.valid());
    }

    @Test
    void shouldAllowSingleCaptureBackward() {
        board.setPiece(Position.fromNotation("E5"), new Piece(PieceColor.WHITE));
        board.setPiece(Position.fromNotation("D4"), new Piece(PieceColor.BLACK));

        MoveResult result = validator.validate(board, PieceColor.WHITE, Move.parse("E5-C3"));
        assertTrue(result.valid());
    }

    @Test
    void shouldRejectCaptureOverOwnPiece() {
        board.setPiece(Position.fromNotation("C3"), new Piece(PieceColor.WHITE));
        board.setPiece(Position.fromNotation("D4"), new Piece(PieceColor.WHITE));

        MoveResult result = validator.validate(board, PieceColor.WHITE, Move.parse("C3-E5"));
        assertFalse(result.valid());
    }

    @Test
    void shouldRejectJumpOverEmptyField() {
        board.setPiece(Position.fromNotation("C3"), new Piece(PieceColor.WHITE));

        MoveResult result = validator.validate(board, PieceColor.WHITE, Move.parse("C3-E5"));
        assertFalse(result.valid());
    }
}