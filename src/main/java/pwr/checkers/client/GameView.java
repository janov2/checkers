package pwr.checkers.client;

import pwr.checkers.model.PieceColor;

/**
 * View interface separating network client logic from UI presentation.
 */
public interface GameView {
    void showWaiting();

    void showStart(PieceColor myColor);

    void showBoard(String board);

    void showTurn(PieceColor currentTurn, boolean myTurn);

    void showMoveOk();

    void showError(String message);

    void showGameOver(String reason);
}
