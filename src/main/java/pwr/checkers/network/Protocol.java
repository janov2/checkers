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

        private final boolean requiresPayload;

        MessageType(boolean requiresPayload) {
            this.requiresPayload = requiresPayload;
        }

        public boolean requiresPayload() {
            return requiresPayload;
        }
    }

    public record Message(MessageType type, String payload) {
        public Message {
            Objects.requireNonNull(type, "type must not be null");
            payload = payload == null ? "" : payload;
        }

        public PieceColor asColor() {
            if (type != MessageType.START && type != MessageType.TURN) {
                throw new IllegalStateException("Message type " + type + " does not carry a PieceColor");
            }
            return PieceColor.valueOf(payload);
        }
    }

    public static String formatMove(String moveNotation) {
        String normalized = normalizeMoveNotation(moveNotation);
        if (!isValidMoveNotation(normalized)) {
            throw new IllegalArgumentException("Invalid move notation: " + moveNotation);
        }
        return formatWithPayload(MessageType.MOVE, normalized);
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
        return formatWithPayload(MessageType.START, color.name());
    }

    public static String formatBoard(String serializedBoard) {
        validateSerializedBoard(serializedBoard);
        return formatWithPayload(MessageType.BOARD, serializedBoard);
    }

    public static String formatTurn(PieceColor color) {
        Objects.requireNonNull(color, "color must not be null");
        return formatWithPayload(MessageType.TURN, color.name());
    }

    public static String formatMoveOk() {
        return MessageType.MOVE_OK.name();
    }

    public static String formatError(String message) {
        return formatWithPayload(MessageType.ERROR, sanitizeSingleLine(message, "Error message"));
    }

    public static String formatGameOver(String reason) {
        return formatWithPayload(MessageType.GAME_OVER, sanitizeSingleLine(reason, "Game over reason"));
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
        String payload = spaceIndex < 0 ? "" : trimmed.substring(spaceIndex + 1).trim();

        MessageType type;
        try {
            type = MessageType.valueOf(commandToken);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown protocol command: " + commandToken, e);
        }

        if (type.requiresPayload() && payload.isEmpty()) {
            throw new IllegalArgumentException("Missing payload for command: " + type);
        }
        if (!type.requiresPayload() && !payload.isEmpty()) {
            throw new IllegalArgumentException("Unexpected payload for command: " + type);
        }

        validatePayload(type, payload);
        return new Message(type, payload);
    }

    private static void validatePayload(MessageType type, String payload) {
        switch (type) {
            case START, TURN -> parseColor(type, payload);
            case BOARD -> validateSerializedBoard(payload);
            case MOVE -> {
                if (payload.contains("\n") || payload.contains("\r")) {
                    throw new IllegalArgumentException("Move payload must be a single line");
                }
            }
            default -> {
                // Other commands only require non-empty single-line payload or no payload.
            }
        }
    }

    private static void parseColor(MessageType type, String payload) {
        try {
            PieceColor.valueOf(payload);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid color for " + type + ": " + payload, e);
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

    private static String formatWithPayload(MessageType type, String payload) {
        return type.name() + " " + payload;
    }
}
