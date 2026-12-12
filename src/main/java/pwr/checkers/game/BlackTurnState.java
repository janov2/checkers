package pwr.checkers.game;

import pwr.checkers.model.PieceColor;

public class BlackTurnState implements GameState {
    @Override
    public PieceColor getActiveColor() {
        return PieceColor.BLACK;
    }

    @Override
    public GameState nextState() {
        return new WhiteTurnState();
    }
}