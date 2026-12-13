package pwr.checkers.network;

import pwr.checkers.model.PieceColor;

import java.util.Locale;

/**
 * Line-based text protocol used for TCP communication between server and clients.
 */
public final class Protocol {
    public static final int BOARD_LENGTH = 64;

    private Protocol() {
    }

    public enum MessageType {
        MOVE,
        RESIGN,
        QUIT,
        WAIT,
        START,
        BOARD,
        TURN,
        MOVE_OK,
        ERROR,
        GAME_OVER
    }

    public record Message(MessageType type, String data) {
        public PieceColor asColor() {
            return PieceColor.valueOf(data);
        }
    }

    public static String format(MessageType type) {
        return type.name();
    }

    public static String format(MessageType type, Object data) {
        return type.name() + " " + data;
    }

    public static String normalizeMove(String rawMove) {
        if (rawMove == null) {
            return "";
        }
        return rawMove.trim().replaceAll("\\s*-\\s*", "-").toUpperCase(Locale.ROOT);
    }

    public static Message parse(String line) {
        if (line == null || line.isBlank()) {
            throw new IllegalArgumentException("Empty message");
        }

        String trimmed = line.trim();
        int space = trimmed.indexOf(' ');
        String command = space < 0 ? trimmed : trimmed.substring(0, space);
        String data = space < 0 ? "" : trimmed.substring(space + 1).trim();

        MessageType type;
        try {
            type = MessageType.valueOf(command);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown command: " + command);
        }

        switch (type) {
            case START, TURN -> {
                if (data.isEmpty()) {
                    throw new IllegalArgumentException("Missing color for " + type);
                }
                PieceColor.valueOf(data);
            }
            case BOARD -> {
                if (data.length() != BOARD_LENGTH) {
                    throw new IllegalArgumentException("Board must have " + BOARD_LENGTH + " characters");
                }
            }
            case MOVE, ERROR, GAME_OVER -> {
                if (data.isEmpty()) {
                    throw new IllegalArgumentException("Missing data for " + type);
                }
            }
            default -> {
                if (!data.isEmpty()) {
                    throw new IllegalArgumentException("Unexpected data for " + type);
                }
            }
        }

        return new Message(type, data);
    }
}
