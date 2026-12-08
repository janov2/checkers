package pwr.checkers.model;

public record Position(int row, int col) {

    public boolean isValid() {
        return row >= 0 && row < 8 && col >= 0 && col < 8;
    }

    public static Position fromNotation(String notation) {
        if (notation == null || notation.length() != 2) {
            throw new IllegalArgumentException("Invalid field notation: " + notation);
        }
        char colChar = Character.toUpperCase(notation.charAt(0));
        char rowChar = notation.charAt(1);

        if (colChar < 'A' || colChar > 'H' || rowChar < '1' || rowChar > '8') {
            throw new IllegalArgumentException("Field out of board bounds: " + notation);
        }

        int col = colChar - 'A';
        int row = 8 - (rowChar - '0');
        return new Position(row, col);
    }
}