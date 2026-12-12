<div align="center">
  <img src="assets/logo.png" alt="Chess v1 Logo" width="140" />
  <h1>Chess v1</h1>
  <p><strong>A fast, clean, standalone UCI chess engine built from scratch in pure Java — rated ~1467 CCRL Blitz Elo.</strong></p>
  <p>
    <img src="https://img.shields.io/badge/Language-Java%2017%2B-orange?style=flat-square" alt="Language" />
    <img src="https://img.shields.io/badge/Protocol-UCI-blue?style=flat-square" alt="Protocol" />
    <img src="https://img.shields.io/badge/CCRL%20Blitz-1467%20%C2%B1%2030%20Elo-brightgreen?style=flat-square" alt="Rating" />
    <img src="https://img.shields.io/badge/License-MIT-lightgrey?style=flat-square" alt="License" />
  </p>
</div>

---

## About the Engine

**Chess v1** is a lightweight, zero-dependency chess engine written by Anirudh. It follows all standard rules of chess (including castling, en passant, promotions, stalemate, checkmate, and the 50-move rule) and works smoothly with any modern chess app that supports the **UCI (Universal Chess Interface)** protocol.

### How Chess v1 Thinks

1. **Smart Time & Depth Management (`Iterative Deepening`)**
   Instead of guessing how deep to search, the engine thinks one depth at a time (`1, 2, 3, ...`) and watches your game clock (`wtime`, `btime`, `winc`, `binc`, `movetime`). It stops cleanly when its time budget is up and always keeps the best move from the last completed search.

2. **Sharp Move Ordering (`PV-First + MVV-LVA`)**
   Alpha-beta pruning works best when strong moves are checked first. Chess v1 searches the best line from the previous depth first, followed by promotions and winning captures (Most Valuable Victim – Least Valuable Attacker), cutting down wasted search work.

3. **Tactical Safety (`Quiescence Search`)**
   At the end of its main search, the engine does not stop blindly in the middle of a trade. It keeps checking captures, promotions, and check evasions until the board settles down—preventing simple blunders where a piece captures something defended.

4. **Balanced Positional Understanding (`Tapered PeSTO Evaluation`)**
   Rather than just counting material, Chess v1 scores piece placement using tuned **PeSTO** middlegame and endgame tables. It smoothly transitions its priorities as pieces come off the board—protecting the king and developing pieces early, then pushing passed pawns and activating the king in the endgame.

5. **Clean Board & Rule Verification (`Perft`)**
   Built on a clear `8×8` board representation with full FEN support and a built-in `Perft` move-generation verifier.

---

## Verified Playing Strength

Tested in a **420-game blitz gauntlet** (`30s + 0.5s` increment via `fastchess` and `Ordo`) against calibrated CCRL Blitz engines—with **0 crashes, 0 timeouts, and 0 illegal moves**:

| Opponent | CCRL Blitz Rating | Chess v1 Score | W / D / L |
| :--- | :---: | :---: | :---: |
| **MinimalChess 0.2** | 908 | **140.0 / 140** (100.0%) | 140 / 0 / 0 |
| **MinimalChess 0.3** | 1425 | **73.0 / 140** (52.1%) | 44 / 58 / 38 |
| **Shallow Blue 2.0.0** | 1579 | **54.0 / 140** (38.6%) | 28 / 52 / 60 |

* **Overall Anchored Rating:** **`1467.1 ± 30.1` Elo** (`267.0 / 420`, `63.6%`)
* **Strict On-Board Rating:** **`1462.3 ± 33.4` Elo** (excluding 4 promotion-format forfeits by MinimalChess 0.3)

---

## Easy Setup (Windows, Mac & Linux)

No coding, no setup commands, and no extra installs needed.

1. **Download** the file for your computer from the [**Releases**](../../releases) page:
   - **Windows:** `chess-v1-windows-x64.exe`
   - **Mac (Apple Silicon):** `chess-v1-macos-arm64`
   - **Linux (x64):** `chess-v1-linux-x64`
2. *(Mac & Linux only)* Allow the file to run by opening Terminal in your download folder and running:
   ```bash
   chmod +x chess-v1-*
   ```
3. **Add to your chess app** (such as **En Croissant**, **Arena**, **CuteChess**, **BanksiaGUI**, or **Lucas Chess**):
   - Open **Engines** → **Add Engine** → choose the file you downloaded.
   - Start playing or analyzing.

---

## Supported UCI Commands

| Command | Support |
| :--- | :--- |
| `uci`, `isready`, `ucinewgame`, `quit` | Full |
| `position startpos` / `position fen ...` + `moves` | Full |
| `go` (`wtime`, `btime`, `winc`, `binc`, `movetime`, `movestogo`, `depth`, `infinite`) | Full |
| `stop` | Full |

---

## Project Structure

```text
src/
 ├── Main.java           # Program entry point
 ├── Uci.java            # UCI protocol & clock management
 ├── Board.java          # 8x8 board state & FEN parser
 ├── Move.java           # Move data & UCI notation
 ├── MoveGenerator.java  # Legal moves, captures, castling & en passant
 ├── Search.java         # Iterative deepening, alpha-beta & quiescence search
 ├── Evaluator.java      # Tapered PeSTO middlegame/endgame evaluation
 └── Perft.java          # Move-generation node counter & verification
```

---

## License

Licensed under the [MIT License](LICENSE).
