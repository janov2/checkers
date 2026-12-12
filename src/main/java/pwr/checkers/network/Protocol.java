package pwr.checkers.network;

import pwr.checkers.model.PieceColor;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Line-based text protocol used for TCP communication between the server and clients.
 */
public final class Protocol {
    public static final int BOARD_LENGTH = 64;
    private static final Pattern MOVE_NOTATION_PATTERN = Pattern.compile("^[A-H][1-8](-[A-H][1-8])+$");

    private Protocol() {
    }

    public enum MessageType {
        MOVE(true),
        RESIGN(false),
        QUIT(false),
        WAIT(false),
        START(true),
        BOARD(true),
        TURN(true),
        MOVE_OK(false),
        ERROR(true),
        GAME_OVER(true);

        private final boolean needsData;

        MessageType(boolean needsData) {
            this.needsData = needsData;
        }

        public boolean needsData() {
            return needsData;
        }
    }

    public record Message(MessageType type, String data) {
        public Message {
            Objects.requireNonNull(type, "type must not be null");
            data = data == null ? "" : data;
        }

        public PieceColor asColor() {
            if (type != MessageType.START && type != MessageType.TURN) {
                throw new IllegalStateException("Message type " + type + " does not contain a color");
            }
            return PieceColor.valueOf(data);
        }
    }

    public static String formatMove(String moveNotation) {
        String normalized = normalizeMoveNotation(moveNotation);
        if (!isValidMoveNotation(normalized)) {
            throw new IllegalArgumentException("Invalid move notation: " + moveNotation);
        }
        return formatLine(MessageType.MOVE, normalized);
    }

    public static String formatResign() {
        return MessageType.RESIGN.name();
    }

    public static String formatQuit() {
        return MessageType.QUIT.name();
    }

    public static String formatWait() {
        return MessageType.WAIT.name();
    }

    public static String formatStart(PieceColor color) {
        Objects.requireNonNull(color, "color must not be null");
        return formatLine(MessageType.START, color.name());
    }

    public static String formatBoard(String serializedBoard) {
        validateSerializedBoard(serializedBoard);
        return formatLine(MessageType.BOARD, serializedBoard);
    }

    public static String formatTurn(PieceColor color) {
        Objects.requireNonNull(color, "color must not be null");
        return formatLine(MessageType.TURN, color.name());
    }

    public static String formatMoveOk() {
        return MessageType.MOVE_OK.name();
    }

    public static String formatError(String message) {
        return formatLine(MessageType.ERROR, sanitizeSingleLine(message, "Error message"));
    }

    public static String formatGameOver(String reason) {
        return formatLine(MessageType.GAME_OVER, sanitizeSingleLine(reason, "Game over reason"));
    }

    public static String normalizeMoveNotation(String rawNotation) {
        if (rawNotation == null) {
            return "";
        }
        return rawNotation.trim()
                .replaceAll("\\s*-\\s*", "-")
                .toUpperCase(Locale.ROOT);
    }

    public static boolean isValidMoveNotation(String notation) {
        return notation != null && MOVE_NOTATION_PATTERN.matcher(notation).matches();
    }

    public static Message parse(String rawLine) {
        if (rawLine == null || rawLine.isBlank()) {
            throw new IllegalArgumentException("Protocol line must not be null or blank");
        }

        String trimmed = rawLine.trim();
        int spaceIndex = trimmed.indexOf(' ');
        String commandToken = spaceIndex < 0 ? trimmed : trimmed.substring(0, spaceIndex);
        String data = spaceIndex < 0 ? "" : trimmed.substring(spaceIndex + 1).trim();

        MessageType type;
        try {
            type = MessageType.valueOf(commandToken);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown protocol command: " + commandToken, e);
        }

        if (type.needsData() && data.isEmpty()) {
            throw new IllegalArgumentException("Missing data for command: " + type);
        }
        if (!type.needsData() && !data.isEmpty()) {
            throw new IllegalArgumentException("Unexpected data for command: " + type);
        }

        validateData(type, data);
        return new Message(type, data);
    }

    private static void validateData(MessageType type, String data) {
        switch (type) {
            case START, TURN -> parseColor(type, data);
            case BOARD -> validateSerializedBoard(data);
            case MOVE -> {
                if (data.contains("\n") || data.contains("\r")) {
                    throw new IllegalArgumentException("Move data must be a single line");
                }
            }
            default -> {
                // Other commands only require non-empty single-line data or no data.
            }
        }
    }

    private static void parseColor(MessageType type, String data) {
        try {
            PieceColor.valueOf(data);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid color for " + type + ": " + data, e);
        }
    }

    private static void validateSerializedBoard(String serializedBoard) {
        if (serializedBoard == null || serializedBoard.length() != BOARD_LENGTH) {
            throw new IllegalArgumentException(
                    "Serialized board must have exactly " + BOARD_LENGTH + " characters");
        }
        for (int i = 0; i < serializedBoard.length(); i++) {
            if (Character.isWhitespace(serializedBoard.charAt(i))) {
                throw new IllegalArgumentException("Serialized board must not contain whitespace");
            }
        }
    }

    private static String sanitizeSingleLine(String text, String fieldName) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be null or blank");
        }
        return text.trim().replaceAll("[\\r\\n]+", " ");
    }

    private static String formatLine(MessageType type, String data) {
        return type.name() + " " + data;
    }
}
