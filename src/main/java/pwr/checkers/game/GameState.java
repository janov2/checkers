package pwr.checkers.game;

import pwr.checkers.model.Board;
import pwr.checkers.model.Move;
import pwr.checkers.model.PieceColor;

public interface GameState {
    PieceColor getActiveColor();

    default MoveResult handleMove(Game game, PieceColor player, Move move) {
        if (player != getActiveColor()) {
            return MoveResult.error("Now it's turn of player: " + getActiveColor());
        }

        Board board = game.getBoard();
        MoveValidator validator = game.getValidator();
        MoveResult validationResult = validator.validate(board, player, move);

        if (!validationResult.valid()) {
            return validationResult;
        }

        board.movePiece(move.from(), move.to());
        if (validator.isCapture(move)) {
            board.removePiece(SingleCaptureRule.getCapturedPosition(move));
        }

        game.setState(nextState());
        return MoveResult.ok();
    }

    GameState nextState();
}