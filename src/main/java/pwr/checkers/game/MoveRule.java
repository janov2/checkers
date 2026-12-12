package pwr.checkers.game;

import pwr.checkers.model.Board;
import pwr.checkers.model.Move;
import pwr.checkers.model.PieceColor;

public interface MoveRule {
    boolean supports(Board board, PieceColor player, Move move);
    MoveResult validate(Board board, PieceColor player, Move move);
}