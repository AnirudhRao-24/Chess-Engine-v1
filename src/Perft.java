import java.util.List;

public class Perft {
    public static long countNodes(Board board, int depth) {
        if (depth == 0) {
            return 1L;
        }

        List<Move> moves = MoveGenerator.generateLegalMoves(board);
        if (depth == 1) {
            return moves.size();
        }

        long nodes = 0L;
        for (Move move : moves) {
            Board next = MoveGenerator.makeMove(board, move);
            nodes += countNodes(next, depth - 1);
        }
        return nodes;
    }

    public static long divide(Board board, int depth) {
        long startTime = System.nanoTime();
        List<Move> moves = MoveGenerator.generateLegalMoves(board);
        long total = 0L;

        for (Move move : moves) {
            long nodes;
            if (depth <= 1) {
                nodes = 1L;
            } else {
                Board next = MoveGenerator.makeMove(board, move);
                nodes = countNodes(next, depth - 1);
            }
            System.out.println(move.toUci() + ": " + nodes);
            total += nodes;
        }

        long elapsedMs = (System.nanoTime() - startTime) / 1_000_000L;
        System.out.printf("Total nodes: %d (%d ms)%n%n", total, elapsedMs);
        return total;
    }

    public static boolean runTest(String name, String fen, int depth, long expected) {
        Board board = new Board();
        board.loadFen(fen);

        long startTime = System.nanoTime();
        long actual = countNodes(board, depth);
        long elapsedMs = Math.max(1L, (System.nanoTime() - startTime) / 1_000_000L);
        long nps = (actual * 1000L) / elapsedMs;

        boolean pass = actual == expected;
        System.out.printf("[%s] %-22s | Depth %d | Expected: %10d | Actual: %10d | %4d ms | %d nps%n",
                pass ? "PASS" : "FAIL", name, depth, expected, actual, elapsedMs, nps);
        return pass;
    }
}