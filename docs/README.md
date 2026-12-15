# Checkers

Multiplayer console checkers game built in Java using a client–server TCP architecture.

For the architecture overview and class diagram, see [Diagram.md](./Diagram.md).

## Requirements

- Java 21
- Maven 3.x

## Wire Protocol

Messages are exchanged as UTF-8 text lines:

| Direction | Message | Description |
| --- | --- | --- |
| Client → Server | `MOVE <A3-B4>` | Submit a move |
| Client → Server | `RESIGN` | Resign the current game |
| Client → Server | `QUIT` | Disconnect from the server |
| Server → Client | `WAIT` | Waiting for the second player |
| Server → Client | `START <WHITE\|BLACK>` | Game started and assigned color |
| Server → Client | `BOARD <64 chars>` | Current board state |
| Server → Client | `TURN <WHITE\|BLACK>` | Active player's turn |
| Server → Client | `MOVE_OK` | Move accepted |
| Server → Client | `ERROR <message>` | Invalid command or illegal move |
| Server → Client | `GAME_OVER <reason>` | Game ended (resignation or disconnect) |

## Build & Run

Compile the project:

```bash
mvn compile
```

Run tests (`JUnit 5`):

```bash
mvn test
```

Start the server (optional `[port]` argument, default `8888`):

```bash
java -cp target/classes pwr.checkers.network.CheckersServer [port]
```

Start a client in a separate terminal (optional `[host] [port]` arguments, default `localhost 8888`):

```bash
java -cp target/classes pwr.checkers.client.CheckersClient [host] [port]
```

## Client Commands

Once both players connect, enter moves in `FROM-TO` format (e.g. `A3-B4`), `resign` to forfeit, or `quit` / `exit` to disconnect.
