# Checkers — Class Diagram

## Architecture Overview

The application is organized into four packages under `pwr.checkers`:

- **`model`** — Core domain types (`Board`, `Field`, `Piece`, `PieceColor`, `Position`, `Move`).
- **`game`** — Turn management and move validation (`Game`, `GameState`, `MoveValidator`, `MoveRule`, `MoveResult`).
  - Uses the **State** pattern (`GameState` implemented by `WhiteTurnState` and `BlackTurnState`) to alternate turns.
  - Uses the **Strategy** pattern (`MoveRule` implemented by `RegularMoveRule` and `SingleCaptureRule`) inside `MoveValidator`.
- **`network`** — TCP multiplayer server and wire protocol (`CheckersServer`, `ClientHandler`, `Protocol`).
- **`client`** — TCP client and console UI (`CheckersClient`, `GameView`, `ConsoleView`), separating network logic from presentation via `GameView`.

## Class Diagram

```mermaid
classDiagram
    direction TB

    namespace model {
        class Board {
            +int SIZE$
            -Field[][] fields
            +empty()$ Board
            +standard()$ Board
            +getField(Position) Field
            +getPiece(Position) Piece
            +setPiece(Position, Piece) void
            +movePiece(Position, Position) void
            +removePiece(Position) void
            +serialize() String
        }

        class Field {
            -Position position
            -boolean dark
            -Piece piece
            +isDark() boolean
            +isEmpty() boolean
        }

        class Piece {
            -PieceColor color
            -boolean king
            +isKing() boolean
            +promoteToKing() void
            +getSymbol() char
        }

        class PieceColor {
            <<enumeration>>
            WHITE
            BLACK
            -int forwardDirection
            -char symbol
            +forwardDirection() int
            +symbol() char
            +opposite() PieceColor
        }

        class Position {
            <<record>>
            +int row
            +int col
            +isValid() boolean
            +fromNotation(String)$ Position
        }

        class Move {
            <<record>>
            +Position from
            +Position to
            +parse(String)$ Move
        }
    }

    namespace game {
        class Game {
            -Board board
            -MoveValidator validator
            -GameState currentState
            +processMove(PieceColor, String) MoveResult
            +serializeBoard() String
            +getCurrentTurn() PieceColor
            ~setState(GameState) void
        }

        class GameState {
            <<interface>>
            +getActiveColor() PieceColor
            +handleMove(Game, PieceColor, Move) MoveResult
            +nextState() GameState
        }

        class WhiteTurnState {
            +getActiveColor() PieceColor
            +nextState() GameState
        }

        class BlackTurnState {
            +getActiveColor() PieceColor
            +nextState() GameState
        }

        class MoveValidator {
            -List~MoveRule~ rules
            +validate(Board, PieceColor, Move) MoveResult
            +isCapture(Move) boolean
        }

        class MoveRule {
            <<interface>>
            +supports(Board, PieceColor, Move) boolean
            +validate(Board, PieceColor, Move) MoveResult
        }

        class RegularMoveRule {
            +supports(Board, PieceColor, Move) boolean
            +validate(Board, PieceColor, Move) MoveResult
        }

        class SingleCaptureRule {
            +supports(Board, PieceColor, Move) boolean
            +validate(Board, PieceColor, Move) MoveResult
            +getCapturedPosition(Move)$ Position
        }

        class MoveResult {
            <<record>>
            +boolean valid
            +String message
            +ok()$ MoveResult
            +error(String)$ MoveResult
        }
    }

    namespace network {
        class CheckersServer {
            +int DEFAULT_PORT$
            -int port
            -Game game
            -ClientHandler whitePlayer
            -ClientHandler blackPlayer
            +open() void
            +start() void
            +stop() void
            ~handleMove(ClientHandler, String) void
            ~handleResign(ClientHandler) void
            ~handleDisconnect(ClientHandler) void
            +main(String[])$ void
        }

        class ClientHandler {
            -Socket socket
            -PieceColor color
            -CheckersServer server
            -boolean connected
            +send(String) void
            +run() void
            +close() void
        }

        class Protocol {
            +int BOARD_LENGTH$
            +format(MessageType)$ String
            +format(MessageType, Object)$ String
            +normalizeMove(String)$ String
            +parse(String)$ Message
        }

        class MessageType {
            <<enumeration>>
            MOVE
            RESIGN
            QUIT
            WAIT
            START
            BOARD
            TURN
            MOVE_OK
            ERROR
            GAME_OVER
        }

        class Message {
            <<record>>
            +MessageType type
            +String data
            +asColor() PieceColor
        }
    }

    namespace client {
        class CheckersClient {
            -String host
            -int port
            -GameView view
            -PieceColor myColor
            +connect() void
            +readCommands(InputStream) void
            +handleUserInput(String) boolean
            +sendMove(String) void
            +close() void
            +main(String[])$ void
        }

        class GameView {
            <<interface>>
            +showWaiting() void
            +showStart(PieceColor) void
            +showBoard(String) void
            +showTurn(PieceColor, boolean) void
            +showMoveOk() void
            +showError(String) void
            +showGameOver(String) void
        }

        class ConsoleView {
            -PrintStream out
            +showWaiting() void
            +showStart(PieceColor) void
            +showBoard(String) void
            +showTurn(PieceColor, boolean) void
            +showMoveOk() void
            +showError(String) void
            +showGameOver(String) void
            +formatBoard(String) String
        }
    }

    %% Model relationships
    Board "1" *-- "64" Field : contains
    Field "1" o-- "0..1" Piece : holds
    Field --> Position : position
    Piece --> PieceColor : color
    Move "1" --> "2" Position : from and to

    %% Game relationships
    Game "1" *-- "1" Board : owns
    Game "1" *-- "1" MoveValidator : owns
    Game "1" --> "1" GameState : currentState
    Game ..> Move : parses
    Game ..> MoveResult : returns
    GameState <|.. WhiteTurnState
    GameState <|.. BlackTurnState
    GameState ..> MoveResult : returns
    MoveValidator "1" *-- "2" MoveRule : applies
    MoveValidator ..> Board : validates on
    MoveValidator ..> MoveResult : returns
    MoveRule <|.. RegularMoveRule
    MoveRule <|.. SingleCaptureRule
    MoveRule ..> Board : inspects
    MoveRule ..> MoveResult : returns

    %% Network relationships
    CheckersServer "1" *-- "1" Game : manages
    CheckersServer "1" *-- "0..2" ClientHandler : manages
    CheckersServer ..> Protocol : uses
    ClientHandler --> CheckersServer : server
    ClientHandler --> PieceColor : color
    ClientHandler ..> Protocol : parses and formats
    Protocol *-- MessageType : defines
    Protocol *-- Message : defines
    Message --> MessageType : type
    Message ..> PieceColor : asColor

    %% Client relationships
    CheckersClient "1" o-- "1" GameView : updates
    CheckersClient "1" --> "0..1" PieceColor : myColor
    CheckersClient ..> Protocol : parses and formats
    GameView <|.. ConsoleView
    ConsoleView ..> Protocol : uses BOARD_LENGTH
```
