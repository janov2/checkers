package pwr.checkers.game;

public record MoveResult(boolean valid, String message) {
    public static MoveResult ok() {
        return new MoveResult(true, "OK");
    }

    public static MoveResult error(String message) {
        return new MoveResult(false, message);
    }
}