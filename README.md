# Chess v1

A lightweight Java UCI chess engine written by Anirudh.

## Features

- **Board & Move Generation** (`Board`, `Move`, `MoveGenerator`, `Perft`): `8x8` board representation with full chess rules (promotions, en passant, castling, half-move clock, and perft utilities).
- **Search** (`Search`): Iterative deepening negamax with alpha-beta pruning, triangular PV-first + MVV-LVA move ordering, quiescence search (with stand-pat, delta pruning, and check evasions), and clock-aware time management.
- **Evaluation** (`Evaluator`): Tapered PeSTO middlegame/endgame piece-square tables blended by material phase.
- **UCI Protocol** (`Uci`, `Main`): Supports `uci`, `isready`, `ucinewgame`, `position`, `go` (`wtime`, `btime`, `winc`, `binc`, `movetime`, `movestogo`, `depth`, `infinite`), `stop`, and `quit`.

## Quick Start

### Option 1: Prebuilt Downloads (Recommended — No Java Required for Native Binaries)

Download the file for your OS from the **Releases** page and load it directly in any UCI chess GUI (Arena, CuteChess, BanksiaGUI, Nibbler, Fastchess):

- **Windows:** `chess-v1-windows-x64.exe`
- **Linux (x64):** `chess-v1-linux-x64` (`chmod +x chess-v1-linux-x64`)
- **macOS (Apple Silicon):** `chess-v1-macos-arm64` (`chmod +x chess-v1-macos-arm64`)
- **Universal JAR (any OS with Java 17+):** `java -jar chess-v1.jar`

### Option 2: Run From Source (Requires Java JDK 17+)

Both launchers automatically compile `src/` on the first run and start the UCI loop:

- **Windows:**
  ```powershell
  .\run.bat
  ```
- **Linux / macOS:**
  ```bash
  chmod +x run.sh
  ./run.sh
  ```

You can also point any UCI chess GUI directly to `run.bat` (Windows) or `run.sh` (Linux/macOS).

## Manual Build & Runnable JAR

Compile manually:

```bash
javac -d out src/*.java
java -cp out Main
```

Package as a cross-platform runnable JAR:

```bash
jar --create --file chess-v1.jar --main-class Main -C out .
java -jar chess-v1.jar
```

## Strength

Tested in a 420-game `fastchess` gauntlet (`tc=30+0.5`) against CCRL Blitz anchors (`MinimalChess 0.2`, `MinimalChess 0.3`, `Shallow Blue 2.0.0`):
- **Ordo Rating:** `1467.1 ± 30.1` CCRL Blitz Elo (`267.0 / 420`, `63.6%`; `1462.3 ± 33.4` across 416 clean on-board games).

## License

MIT License — see [LICENSE](LICENSE).
