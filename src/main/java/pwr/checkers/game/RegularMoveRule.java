package pwr.checkers.game;

import pwr.checkers.model.Board;
import pwr.checkers.model.Move;
import pwr.checkers.model.PieceColor;

public class RegularMoveRule implements MoveRule {

    @Override
    public boolean supports(Board board, PieceColor player, Move move) {
        int dRow = Math.abs(move.to().row() - move.from().row());
        int dCol = Math.abs(move.to().col() - move.from().col());
        return dRow == 1 && dCol == 1;
    }

    @Override
    public MoveResult validate(Board board, PieceColor player, Move move) {
        int dRow = move.to().row() - move.from().row();
        if (dRow != player.forwardDirection()) {
            return MoveResult.error("Regular piece can only move diagonally forward.");
        }
        return MoveResult.ok();
    }
}