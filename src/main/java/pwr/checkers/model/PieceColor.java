package pwr.checkers.model;

public enum PieceColor {
    WHITE(-1, 'w'),
    BLACK(1, 'b');

    private final int forwardDirection;
    private final char symbol;

    PieceColor(int forwardDirection, char symbol) {
        this.forwardDirection = forwardDirection;
        this.symbol = symbol;
    }

    public int forwardDirection() { return forwardDirection; }
    public char symbol() { return symbol; }
    public PieceColor opposite() { return this == WHITE ? BLACK : WHITE; }
}