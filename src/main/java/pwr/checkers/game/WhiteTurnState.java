package pwr.checkers.game;

import pwr.checkers.model.PieceColor;

public class WhiteTurnState implements GameState {
    @Override
    public PieceColor getActiveColor() {
        return PieceColor.WHITE;
    }

    @Override
    public GameState nextState() {
        return new BlackTurnState();
    }
}