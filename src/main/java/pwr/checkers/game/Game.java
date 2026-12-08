package pwr.checkers.game;

import pwr.checkers.model.PieceColor;

public class Game {
    private PieceColor currentTurn = PieceColor.WHITE;

    public synchronized MoveResult processMove(PieceColor player, String moveNotation) {
        if (player != currentTurn) {
            return MoveResult.error("Now it's turn of player: " + currentTurn);
        }
        currentTurn = currentTurn.opposite();
        return MoveResult.ok();
    }

    public synchronized String serializeBoard() {
        return ".b.b.b.b"
                + "b.b.b.b."
                + ".b.b.b.b"
                + "........"
                + "........"
                + "w.w.w.w."
                + ".w.w.w.w"
                + "w.w.w.w.";
    }

    public synchronized PieceColor getCurrentTurn() {
        return currentTurn;
    }
}