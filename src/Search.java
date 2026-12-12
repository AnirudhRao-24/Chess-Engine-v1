import java.util.List;

public class Search {
    public static final int MATE_SCORE = 30000;
    private static final int INF = 50000;
    public static final int MAX_DEPTH = 64;

    private static final int PV_BONUS = 1_000_000;
    private static final int PROMOTION_BONUS = 50_000;
    private static final int CAPTURE_BONUS = 10_000;

    public static long nodesSearched;
    public static int lastScore;
    public static int lastDepth;

    private static volatile boolean stopRequested;
    private static volatile boolean timeExceeded;
    private static long hardDeadlineNanos;
    private static boolean allowAbort;

    private static final Move[][] pvTable = new Move[MAX_DEPTH + 1][MAX_DEPTH + 1];
    private static final int[] pvLength = new int[MAX_DEPTH + 1];
    private static final Move[] prevPv = new Move[MAX_DEPTH + 1];
    private static int prevPvLength = 0;

    public static void requestStop() {
        stopRequested = true;
    }

    public static Move findBestMove(Board board, int depth) {
        return findBestMove(board, depth, Long.MAX_VALUE / 4, Long.MAX_VALUE / 4, null);
    }

    public static Move findBestMove(Board board, int maxDepth, long softLimitMs, long hardLimitMs, SearchListener listener) {
        nodesSearched = 0;
        lastScore = 0;
        lastDepth = 0;
        prevPvLength = 0;
        stopRequested = false;
        timeExceeded = false;

        long startNanos = System.nanoTime();
        hardDeadlineNanos = (hardLimitMs >= Long.MAX_VALUE / 8)
                ? Long.MAX_VALUE
                : startNanos + hardLimitMs * 1_000_000L;

        List<Move> rootMoves = MoveGenerator.generateLegalMoves(board);
        if (rootMoves.isEmpty()) {
            return null;
        }

        orderMoves(board, rootMoves, null);

        Move completedBestMove = rootMoves.get(0);
        int completedBestScore = 0;

        int clampedMaxDepth = Math.min(Math.max(1, maxDepth), MAX_DEPTH);

        for (int depth = 1; depth <= clampedMaxDepth; depth++) {
            if (depth > 1) {
                long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;
                if (stopRequested || timeExceeded || elapsedMs >= softLimitMs) {
                    break;
                }
            }

            // Never abort depth 1 so we always return a searched legal move.
            allowAbort = (depth > 1);

            Move pvHint = (prevPvLength > 0) ? prevPv[0] : completedBestMove;
            orderMoves(board, rootMoves, pvHint);

            pvLength[0] = 0;
            Move bestMoveThisDepth = rootMoves.get(0);
            int bestScoreThisDepth = -INF;
            int alpha = -INF;
            int beta = INF;

            for (Move move : rootMoves) {
                boolean followPv = (prevPvLength > 1 && sameMove(move, pvHint));
                Board next = MoveGenerator.makeMove(board, move);
                int score = -negamax(next, depth - 1, -beta, -alpha, 1, followPv);

                if (allowAbort && (stopRequested || timeExceeded)) {
                    break;
                }

                if (score > bestScoreThisDepth) {
                    bestScoreThisDepth = score;
                    bestMoveThisDepth = move;
                }
                if (score > alpha) {
                    alpha = score;
                    updatePv(0, move);
                }
            }

            if (allowAbort && (stopRequested || timeExceeded)) {
                break;
            }

            completedBestMove = bestMoveThisDepth;
            completedBestScore = bestScoreThisDepth;
            lastScore = completedBestScore;
            lastDepth = depth;

            prevPvLength = pvLength[0];
            if (prevPvLength > 0) {
                System.arraycopy(pvTable[0], 0, prevPv, 0, prevPvLength);
            } else {
                prevPv[0] = completedBestMove;
                prevPvLength = 1;
            }

            if (listener != null) {
                long elapsedMs = Math.max(1L, (System.nanoTime() - startNanos) / 1_000_000L);
                listener.onDepthCompleted(depth, completedBestScore, nodesSearched, elapsedMs, completedBestMove);
            }

            if (Math.abs(completedBestScore) >= MATE_SCORE - MAX_DEPTH) {
                break;
            }
        }

        lastScore = completedBestScore;
        return completedBestMove;
    }

    public interface SearchListener {
        void onDepthCompleted(int depth, int score, long nodes, long elapsedMs, Move bestMove);
    }

    private static void updatePv(int ply, Move bestMove) {
        pvTable[ply][ply] = bestMove;
        int childLen = (ply + 1 < MAX_DEPTH) ? pvLength[ply + 1] : ply + 1;
        for (int nextPly = ply + 1; nextPly < childLen; nextPly++) {
            pvTable[ply][nextPly] = pvTable[ply + 1][nextPly];
        }
        pvLength[ply] = Math.max(ply + 1, childLen);
    }

    private static boolean sameMove(Move a, Move b) {
        if (a == null || b == null) {
            return false;
        }
        return a.fromRow == b.fromRow
                && a.fromCol == b.fromCol
                && a.toRow == b.toRow
                && a.toCol == b.toCol
                && a.promotion == b.promotion;
    }

    private static boolean shouldStop() {
        if (!allowAbort) {
            return false;
        }
        if (stopRequested) {
            return true;
        }
        if ((nodesSearched & 1023L) == 0L && System.nanoTime() >= hardDeadlineNanos) {
            timeExceeded = true;
            return true;
        }
        return false;
    }

    private static int negamax(Board board, int depth, int alpha, int beta, int ply, boolean followPv) {
        if (ply < MAX_DEPTH) {
            pvLength[ply] = ply;
        }
        nodesSearched++;
        if (shouldStop()) {
            return 0;
        }

        if (ply >= MAX_DEPTH || depth == 0) {
            return quiescence(board, alpha, beta, ply);
        }

        List<Move> moves = MoveGenerator.generateLegalMoves(board);
        if (moves.isEmpty()) {
            if (MoveGenerator.isKingInCheck(board, board.whiteToMove)) {
                return -MATE_SCORE + ply;
            }
            return 0;
        }

        if (board.halfMoveClock >= 100) {
            return 0;
        }

        Move pvHint = (followPv && ply < prevPvLength) ? prevPv[ply] : null;
        orderMoves(board, moves, pvHint);

        int bestScore = -INF;
        for (Move move : moves) {
            boolean childFollowPv = (followPv && pvHint != null && sameMove(move, pvHint));
            Board next = MoveGenerator.makeMove(board, move);
            int score = -negamax(next, depth - 1, -beta, -alpha, ply + 1, childFollowPv);
            if (allowAbort && (stopRequested || timeExceeded)) {
                return 0;
            }
            if (score > bestScore) {
                bestScore = score;
            }
            if (score > alpha) {
                alpha = score;
                updatePv(ply, move);
                if (alpha >= beta) {
                    break;
                }
            }
        }
        return bestScore;
    }

    private static int quiescence(Board board, int alpha, int beta, int ply) {
        nodesSearched++;
        if (shouldStop()) {
            return 0;
        }

        if (ply >= MAX_DEPTH) {
            return Evaluator.evaluate(board);
        }

        boolean inCheck = MoveGenerator.isKingInCheck(board, board.whiteToMove);
        List<Move> moves;
        int bestScore;
        int standPat = 0;

        if (inCheck) {
            moves = MoveGenerator.generateLegalMoves(board);
            if (moves.isEmpty()) {
                return -MATE_SCORE + ply;
            }
            if (board.halfMoveClock >= 100) {
                return 0;
            }
            bestScore = -INF;
        } else {
            if (board.halfMoveClock >= 100) {
                return 0;
            }
            standPat = Evaluator.evaluate(board);
            if (standPat >= beta) {
                return standPat;
            }
            if (standPat > alpha) {
                alpha = standPat;
            }
            bestScore = standPat;
            moves = MoveGenerator.generatePseudoLegalCaptures(board);
        }

        orderMoves(board, moves, null);

        for (Move move : moves) {
            if (!inCheck && move.promotion == Board.EMPTY) {
                int victim = board.squares[move.toRow][move.toCol];
                int gain = (victim != Board.EMPTY) ? Evaluator.pieceValue(victim) : Evaluator.PAWN;
                if (standPat + gain + 200 < alpha) {
                    continue;
                }
            }

            Board next = MoveGenerator.makeMove(board, move);
            if (!inCheck && MoveGenerator.isKingInCheck(next, board.whiteToMove)) {
                continue;
            }

            int score = -quiescence(next, -beta, -alpha, ply + 1);
            if (allowAbort && (stopRequested || timeExceeded)) {
                return 0;
            }
            if (score > bestScore) {
                bestScore = score;
            }
            if (score > alpha) {
                alpha = score;
                if (alpha >= beta) {
                    break;
                }
            }
        }
        return bestScore;
    }

    private static void orderMoves(Board board, List<Move> moves, Move pvHint) {
        int n = moves.size();
        if (n <= 1) {
            return;
        }

        int[] scores = new int[n];
        for (int i = 0; i < n; i++) {
            scores[i] = scoreMove(board, moves.get(i), pvHint);
        }

        // Insertion sort avoids boxing/comparator overhead on small move lists.
        for (int i = 1; i < n; i++) {
            Move keyMove = moves.get(i);
            int keyScore = scores[i];
            int j = i - 1;
            while (j >= 0 && scores[j] < keyScore) {
                moves.set(j + 1, moves.get(j));
                scores[j + 1] = scores[j];
                j--;
            }
            moves.set(j + 1, keyMove);
            scores[j + 1] = keyScore;
        }
    }

    private static int scoreMove(Board board, Move move, Move pvHint) {
        if (sameMove(move, pvHint)) {
            return PV_BONUS;
        }

        int score = 0;
        int attacker = board.squares[move.fromRow][move.fromCol];
        int victim = board.squares[move.toRow][move.toCol];

        if (victim != Board.EMPTY) {
            score += CAPTURE_BONUS + 10 * Evaluator.pieceValue(victim) - Evaluator.pieceValue(attacker);
        } else if (move.isEnPassant) {
            score += CAPTURE_BONUS + 10 * Evaluator.PAWN - Evaluator.PAWN;
        }

        if (move.promotion != Board.EMPTY) {
            score += PROMOTION_BONUS + Evaluator.pieceValue(move.promotion);
        }

        return score;
    }
}