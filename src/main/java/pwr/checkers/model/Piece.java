package pwr.checkers.model;

public class Piece {
    private final PieceColor color;
    private boolean king;

    public Piece(PieceColor color) {
        this(color, false);
    }

    public Piece(PieceColor color, boolean king) {
        this.color = color;
        this.king = king;
    }

    public PieceColor getColor() {
        return color;
    }

    public boolean isKing() {
        return king;
    }

    public void promoteToKing() {
        this.king = true;
    }

    public char getSymbol() {
        return king ? Character.toUpperCase(color.symbol()) : color.symbol();
    }
}