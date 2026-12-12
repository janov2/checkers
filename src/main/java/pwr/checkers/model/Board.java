package pwr.checkers.model;

public class Board {
    public static final int SIZE = 8;
    private final Field[][] fields = new Field[SIZE][SIZE];

    private Board() {
        for (int row = 0; row < SIZE; row++) {
            for (int col = 0; col < SIZE; col++) {
                fields[row][col] = new Field(new Position(row, col));
            }
        }
    }

    public static Board empty() {
        return new Board();
    }

    public static Board standard() {
        Board board = new Board();
        for (int row = 0; row < SIZE; row++) {
            for (int col = 0; col < SIZE; col++) {
                Field field = board.fields[row][col];
                if (!field.isDark()) {
                    continue;
                }
                if (row < 3) {
                    field.setPiece(new Piece(PieceColor.BLACK));
                } else if (row > 4) {
                    field.setPiece(new Piece(PieceColor.WHITE));
                }
            }
        }
        return board;
    }

    public Field getField(Position position) {
        if (position == null || !position.isValid()) {
            throw new IllegalArgumentException("Invalid board position: " + position);
        }
        return fields[position.row()][position.col()];
    }

    public Piece getPiece(Position position) {
        return getField(position).getPiece();
    }

    public void setPiece(Position position, Piece piece) {
        getField(position).setPiece(piece);
    }

    public void movePiece(Position from, Position to) {
        Piece piece = getPiece(from);
        setPiece(to, piece);
        setPiece(from, null);
    }

    public void removePiece(Position position) {
        setPiece(position, null);
    }

    public String serialize() {
        StringBuilder sb = new StringBuilder(SIZE * SIZE);
        for (int row = 0; row < SIZE; row++) {
            for (int col = 0; col < SIZE; col++) {
                Piece piece = fields[row][col].getPiece();
                sb.append(piece == null ? '.' : piece.getSymbol());
            }
        }
        return sb.toString();
    }
}