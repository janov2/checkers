package pwr.checkers.model;

public record Move(Position from, Position to) {

    public static Move parse(String rawMove) {
        if (rawMove == null || rawMove.isBlank()) {
            throw new IllegalArgumentException("Move cannot be empty.");
        }
        String[] parts = rawMove.trim().split("-");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid move format. Expected e.g. A3-B4");
        }
        Position from = Position.fromNotation(parts[0].trim());
        Position to = Position.fromNotation(parts[1].trim());
        return new Move(from, to);
    }
}