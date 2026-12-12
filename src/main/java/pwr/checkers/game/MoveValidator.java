package pwr.checkers.game;

import java.util.List;
import pwr.checkers.model.Board;
import pwr.checkers.model.Field;
import pwr.checkers.model.Move;
import pwr.checkers.model.Piece;
import pwr.checkers.model.PieceColor;

public class MoveValidator {
    private final List<MoveRule> rules;

    public MoveValidator() {
        this.rules = List.of(
                new RegularMoveRule(),
                new SingleCaptureRule()
        );
    }

    public MoveResult validate(Board board, PieceColor player, Move move) {
        if (move == null || !move.from().isValid() || !move.to().isValid()) {
            return MoveResult.error("Move coordinates are out of bounds.");
        }

        Field fromField = board.getField(move.from());
        Field toField = board.getField(move.to());

        if (!fromField.isDark() || !toField.isDark()) {
            return MoveResult.error("Moves are allowed only on dark fields.");
        }

        Piece movingPiece = fromField.getPiece();
        if (movingPiece == null) {
            return MoveResult.error("No piece on the starting field.");
        }
        if (movingPiece.getColor() != player) {
            return MoveResult.error("Selected piece belongs to the opponent.");
        }
        if (!toField.isEmpty()) {
            return MoveResult.error("Destination field is already occupied.");
        }

        for (MoveRule rule : rules) {
            if (rule.supports(board, player, move)) {
                return rule.validate(board, player, move);
            }
        }

        return MoveResult.error("Illegal move geometry.");
    }

    public boolean isCapture(Move move) {
        return Math.abs(move.to().row() - move.from().row()) == 2
                && Math.abs(move.to().col() - move.from().col()) == 2;
    }
}