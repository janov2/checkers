package pwr.checkers.game;

import pwr.checkers.model.Board;
import pwr.checkers.model.Move;
import pwr.checkers.model.Piece;
import pwr.checkers.model.PieceColor;
import pwr.checkers.model.Position;

public class SingleCaptureRule implements MoveRule {

    @Override
    public boolean supports(Board board, PieceColor player, Move move) {
        int dRow = Math.abs(move.to().row() - move.from().row());
        int dCol = Math.abs(move.to().col() - move.from().col());
        return dRow == 2 && dCol == 2;
    }

    @Override
    public MoveResult validate(Board board, PieceColor player, Move move) {
        Position mid = getCapturedPosition(move);
        Piece middlePiece = board.getPiece(mid);

        if (middlePiece == null) {
            return MoveResult.error("Cannot jump over an empty field.");
        }
        if (middlePiece.getColor() == player) {
            return MoveResult.error("Cannot capture your own piece.");
        }
        return MoveResult.ok();
    }

    public static Position getCapturedPosition(Move move) {
        int midRow = (move.from().row() + move.to().row()) / 2;
        int midCol = (move.from().col() + move.to().col()) / 2;
        return new Position(midRow, midCol);
    }
}