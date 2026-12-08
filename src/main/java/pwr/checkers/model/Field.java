package pwr.checkers.model;

public class Field {
    private final Position position;
    private final boolean dark;
    private Piece piece;

    public Field(Position position) {
        this.position = position;
        this.dark = (position.row() + position.col()) % 2 == 1;
    }

    public Position getPosition() {
        return position;
    }

    public boolean isDark() {
        return dark;
    }

    public boolean isEmpty() {
        return piece == null;
    }

    public Piece getPiece() {
        return piece;
    }

    public void setPiece(Piece piece) {
        this.piece = piece;
    }
}