package pwr.checkers.client;

import pwr.checkers.model.PieceColor;
import pwr.checkers.network.Protocol;

import java.io.PrintStream;

/**
 * Console implementation of {@link GameView}.
 */
public class ConsoleView implements GameView {
    private final PrintStream out;

    public ConsoleView() {
        this(System.out);
    }

    public ConsoleView(PrintStream out) {
        this.out = out;
    }

    @Override
    public void showWaiting() {
        out.println("Waiting for second player...");
    }

    @Override
    public void showStart(PieceColor myColor) {
        out.println("Game started. Your color: " + myColor);
    }

    @Override
    public void showBoard(String board) {
        out.println();
        out.print(formatBoard(board));
    }

    @Override
    public void showTurn(PieceColor currentTurn, boolean myTurn) {
        if (myTurn) {
            out.println("Your turn (" + currentTurn + "). Enter move (e.g. A3-B4), 'resign' or 'quit':");
        } else {
            out.println("Opponent's turn (" + currentTurn + "). Please wait...");
        }
    }

    @Override
    public void showMoveOk() {
        out.println("Move accepted.");
    }

    @Override
    public void showError(String message) {
        out.println("Error: " + message);
    }

    @Override
    public void showGameOver(String reason) {
        out.println("Game over: " + reason);
    }

    public String formatBoard(String board) {
        if (board == null || board.length() != Protocol.BOARD_LENGTH) {
            throw new IllegalArgumentException("Board must have " + Protocol.BOARD_LENGTH + " characters");
        }

        StringBuilder sb = new StringBuilder();
        sb.append("  A B C D E F G H").append(System.lineSeparator());
        for (int row = 0; row < 8; row++) {
            int rank = 8 - row;
            sb.append(rank).append(' ');
            for (int col = 0; col < 8; col++) {
                char cell = board.charAt(row * 8 + col);
                boolean dark = (row + col) % 2 == 1;
                char display = (cell == '.' && !dark) ? ' ' : cell;
                sb.append(display).append(' ');
            }
            sb.append(rank).append(System.lineSeparator());
        }
        sb.append("  A B C D E F G H").append(System.lineSeparator());
        return sb.toString();
    }
}
