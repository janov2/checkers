package pwr.checkers.game;

import java.util.ArrayList;
import java.util.List;
import pwr.checkers.model.Board;
import pwr.checkers.model.Move;
import pwr.checkers.model.PieceColor;
import pwr.checkers.model.Position;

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

    public synchronized List<String> getLegalMoves() {
        List<String> moves = new ArrayList<>();
        PieceColor turn = getCurrentTurn();
        for (int r1 = 0; r1 < Board.SIZE; r1++) {
            for (int c1 = 0; c1 < Board.SIZE; c1++) {
                Position from = new Position(r1, c1);
                for (int r2 = 0; r2 < Board.SIZE; r2++) {
                    for (int c2 = 0; c2 < Board.SIZE; c2++) {
                        Move move = new Move(from, new Position(r2, c2));
                        if (validator.validate(board, turn, move).valid()) {
                            moves.add(toNotation(move.from()) + "-" + toNotation(move.to()));
                        }
                    }
                }
            }
        }
        return moves;
    }

    public synchronized boolean isGameOver() {
        return false;
    }

    public synchronized String getGameOverReason() {
        return null;
    }

    private static String toNotation(Position p) {
        return "" + (char) ('A' + p.col()) + (8 - p.row());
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