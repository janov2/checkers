package pwr.checkers.game;

import pwr.checkers.model.Board;
import pwr.checkers.model.Move;
import pwr.checkers.model.PieceColor;

public class Game {
    private final Board board;
    private final MoveValidator validator;
    private GameState currentState;

    public Game() {
        this(Board.standard());
    }

    public Game(Board board) {
        this.board = board;
        this.validator = new MoveValidator();
        this.currentState = new WhiteTurnState();
    }

    public synchronized MoveResult processMove(PieceColor player, String moveNotation) {
        if (player == null) {
            return MoveResult.error("Player cannot be null.");
        }
        try {
            Move move = Move.parse(moveNotation);
            return currentState.handleMove(this, player, move);
        } catch (IllegalArgumentException e) {
            return MoveResult.error(e.getMessage());
        }
    }

    public synchronized String serializeBoard() {
        return board.serialize();
    }

    public synchronized PieceColor getCurrentTurn() {
        return currentState.getActiveColor();
    }

    Board getBoard() {
        return board;
    }

    MoveValidator getValidator() {
        return validator;
    }

    void setState(GameState nextState) {
        this.currentState = nextState;
    }
}