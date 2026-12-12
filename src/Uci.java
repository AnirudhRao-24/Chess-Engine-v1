import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.List;

public class Uci {
    private static final String ENGINE_NAME = "Chess v1";
    private static final String ENGINE_AUTHOR = "Anirudh";
    private static final int DEFAULT_DEPTH = 4;
    private static final long MOVE_OVERHEAD_MS = 35L;

    private Board board = new Board();
    private Thread searchThread;

    public void loop() throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        String line;

        while ((line = reader.readLine()) != null) {
            line = line.trim();
            if (line.isEmpty()) {
                continue;
            }

            if (line.equals("uci")) {
                System.out.println("id name " + ENGINE_NAME);
                System.out.println("id author " + ENGINE_AUTHOR);
                System.out.println("uciok");
                System.out.flush();
            } else if (line.equals("isready")) {
                System.out.println("readyok");
                System.out.flush();
            } else if (line.equals("ucinewgame")) {
                stopSearchAndWait();
                board = new Board();
            } else if (line.startsWith("position")) {
                stopSearchAndWait();
                handlePosition(line);
            } else if (line.startsWith("go")) {
                stopSearchAndWait();
                handleGo(line);
            } else if (line.equals("stop")) {
                Search.requestStop();
            } else if (line.equals("quit")) {
                stopSearchAndWait();
                break;
            }
        }
    }

    private void stopSearchAndWait() {
        if (searchThread != null && searchThread.isAlive()) {
            Search.requestStop();
            try {
                searchThread.join();
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void handlePosition(String line) {
        String[] tokens = line.split("\\s+");
        int idx = 1;
        if (idx >= tokens.length) {
            return;
        }

        if (tokens[idx].equals("startpos")) {
            board.loadFen(Board.START_FEN);
            idx++;
        } else if (tokens[idx].equals("fen")) {
            idx++;
            StringBuilder fen = new StringBuilder();
            while (idx < tokens.length && !tokens[idx].equals("moves")) {
                if (fen.length() > 0) {
                    fen.append(' ');
                }
                fen.append(tokens[idx]);
                idx++;
            }
            board.loadFen(fen.toString());
        }

        if (idx < tokens.length && tokens[idx].equals("moves")) {
            idx++;
            while (idx < tokens.length) {
                applyUciMove(tokens[idx]);
                idx++;
            }
        }
    }

    private void applyUciMove(String uciMove) {
        List<Move> legalMoves = MoveGenerator.generateLegalMoves(board);
        for (Move move : legalMoves) {
            if (move.toUci().equals(uciMove)) {
                board = MoveGenerator.makeMove(board, move);
                return;
            }
        }
    }

    private void handleGo(String line) {
        int depth = -1;
        long wtime = -1;
        long btime = -1;
        long winc = 0;
        long binc = 0;
        long movetime = -1;
        int movestogo = -1;
        boolean infinite = false;

        String[] tokens = line.split("\\s+");
        for (int i = 1; i < tokens.length; i++) {
            String tok = tokens[i];
            if (tok.equals("infinite")) {
                infinite = true;
            } else if (i + 1 < tokens.length) {
                try {
                    switch (tok) {
                        case "depth" -> depth = Math.max(1, Integer.parseInt(tokens[++i]));
                        case "wtime" -> wtime = Math.max(0L, Long.parseLong(tokens[++i]));
                        case "btime" -> btime = Math.max(0L, Long.parseLong(tokens[++i]));
                        case "winc" -> winc = Math.max(0L, Long.parseLong(tokens[++i]));
                        case "binc" -> binc = Math.max(0L, Long.parseLong(tokens[++i]));
                        case "movetime" -> movetime = Math.max(1L, Long.parseLong(tokens[++i]));
                        case "movestogo" -> movestogo = Math.max(1, Integer.parseInt(tokens[++i]));
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }

        int maxDepth;
        long softLimitMs;
        long hardLimitMs;

        if (infinite) {
            maxDepth = Search.MAX_DEPTH;
            softLimitMs = Long.MAX_VALUE / 4;
            hardLimitMs = Long.MAX_VALUE / 4;
        } else if (movetime > 0) {
            maxDepth = (depth > 0) ? depth : Search.MAX_DEPTH;
            hardLimitMs = Math.max(10L, movetime - MOVE_OVERHEAD_MS);
            softLimitMs = hardLimitMs;
        } else if (wtime >= 0 || btime >= 0) {
            maxDepth = (depth > 0) ? depth : Search.MAX_DEPTH;
            long remaining = board.whiteToMove ? wtime : btime;
            long inc = board.whiteToMove ? winc : binc;
            if (remaining < 0) {
                remaining = 1000L;
            }

            long usable = Math.max(10L, remaining - MOVE_OVERHEAD_MS);
            int divisor = (movestogo > 0) ? Math.min(movestogo, 30) : 25;
            long base = remaining / divisor + (inc * 3L) / 4L;
            if (base < 15L) {
                base = Math.min(usable, Math.max(10L, remaining / 2L));
            }

            hardLimitMs = Math.min(usable, Math.max(15L, Math.min(remaining / 4L + inc, base * 2L)));
            softLimitMs = Math.min(hardLimitMs, Math.max(10L, (base * 6L) / 10L));
        } else {
            maxDepth = (depth > 0) ? depth : DEFAULT_DEPTH;
            softLimitMs = Long.MAX_VALUE / 4;
            hardLimitMs = Long.MAX_VALUE / 4;
        }

        final Board searchBoard = board.copy();
        final int fMaxDepth = maxDepth;
        final long fSoft = softLimitMs;
        final long fHard = hardLimitMs;

        searchThread = new Thread(() -> runSearch(searchBoard, fMaxDepth, fSoft, fHard), "uci-search");
        searchThread.start();
    }

    private static void runSearch(Board searchBoard, int maxDepth, long softLimitMs, long hardLimitMs) {
        Move best = Search.findBestMove(searchBoard, maxDepth, softLimitMs, hardLimitMs,
                (depth, score, nodes, elapsedMs, move) -> printInfo(depth, score, nodes, elapsedMs, move));

        if (best == null) {
            System.out.println("bestmove 0000");
        } else {
            System.out.println("bestmove " + best.toUci());
        }
        System.out.flush();
    }

    private static void printInfo(int depth, int score, long nodes, long elapsedMs, Move move) {
        String scoreStr;
        if (Math.abs(score) >= Search.MATE_SCORE - Search.MAX_DEPTH) {
            int plies = Search.MATE_SCORE - Math.abs(score);
            int mateIn = (plies + 1) / 2;
            scoreStr = "mate " + (score > 0 ? mateIn : -mateIn);
        } else {
            scoreStr = "cp " + score;
        }
        long nps = (nodes * 1000L) / Math.max(1L, elapsedMs);
        System.out.printf("info depth %d score %s nodes %d nps %d time %d pv %s%n",
                depth, scoreStr, nodes, nps, elapsedMs, move.toUci());
        System.out.flush();
    }
}