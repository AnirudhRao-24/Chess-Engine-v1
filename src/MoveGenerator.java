import java.util.ArrayList;
import java.util.List;

public class MoveGenerator {
    private static final int[][] KNIGHT_OFFSETS = {
        {-2, -1}, {-2, 1}, {-1, -2}, {-1, 2},
        {1, -2}, {1, 2}, {2, -1}, {2, 1}
    };

    private static final int[][] KING_OFFSETS = {
        {-1, -1}, {-1, 0}, {-1, 1},
        {0, -1},           {0, 1},
        {1, -1},  {1, 0},  {1, 1}
    };

    private static final int[][] BISHOP_DIRS = {
        {-1, -1}, {-1, 1}, {1, -1}, {1, 1}
    };

    private static final int[][] ROOK_DIRS = {
        {-1, 0}, {1, 0}, {0, -1}, {0, 1}
    };

    public static List<Move> generateLegalMoves(Board board) {
        List<Move> pseudoMoves = generatePseudoLegalMoves(board);
        List<Move> legalMoves = new ArrayList<>();
        boolean sideThatMoved = board.whiteToMove;

        for (Move move : pseudoMoves) {
            Board next = makeMove(board, move);
            if (!isKingInCheck(next, sideThatMoved)) {
                legalMoves.add(move);
            }
        }
        return legalMoves;
    }

    public static List<Move> generatePseudoLegalMoves(Board board) {
        return generatePseudoLegalMoves(board, false);
    }

    public static List<Move> generatePseudoLegalCaptures(Board board) {
        return generatePseudoLegalMoves(board, true);
    }

    private static List<Move> generatePseudoLegalMoves(Board board, boolean capturesOnly) {
        List<Move> moves = new ArrayList<>();
        boolean white = board.whiteToMove;

        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                int piece = board.squares[r][c];
                if (piece == Board.EMPTY) continue;
                if (white && piece < 0) continue;
                if (!white && piece > 0) continue;

                switch (Math.abs(piece)) {
                    case 1 -> generatePawnMoves(board, r, c, white, capturesOnly, moves);
                    case 2 -> generateKnightMoves(board, r, c, white, capturesOnly, moves);
                    case 3 -> generateSlidingMoves(board, r, c, white, BISHOP_DIRS, capturesOnly, moves);
                    case 4 -> generateSlidingMoves(board, r, c, white, ROOK_DIRS, capturesOnly, moves);
                    case 5 -> {
                        generateSlidingMoves(board, r, c, white, BISHOP_DIRS, capturesOnly, moves);
                        generateSlidingMoves(board, r, c, white, ROOK_DIRS, capturesOnly, moves);
                    }
                    case 6 -> generateKingMoves(board, r, c, white, capturesOnly, moves);
                }
            }
        }
        return moves;
    }

    private static void generatePawnMoves(Board board, int r, int c, boolean white, boolean capturesOnly, List<Move> moves) {
        int dir = white ? -1 : 1;
        int startRow = white ? 6 : 1;
        int promoRow = white ? 0 : 7;

        int oneStep = r + dir;
        if (Board.inBounds(oneStep, c) && board.squares[oneStep][c] == Board.EMPTY) {
            if (oneStep == promoRow) {
                addPromotions(r, c, oneStep, c, white, moves);
            } else if (!capturesOnly) {
                moves.add(new Move(r, c, oneStep, c));
            }

            if (!capturesOnly) {
                int twoStep = r + 2 * dir;
                if (r == startRow && board.squares[twoStep][c] == Board.EMPTY) {
                    moves.add(new Move(r, c, twoStep, c));
                }
            }
        }

        int[] captureCols = {c - 1, c + 1};
        for (int nc : captureCols) {
            if (!Board.inBounds(oneStep, nc)) continue;

            int target = board.squares[oneStep][nc];
            boolean isEnemy = white ? target < 0 : target > 0;

            if (isEnemy) {
                if (oneStep == promoRow) {
                    addPromotions(r, c, oneStep, nc, white, moves);
                } else {
                    moves.add(new Move(r, c, oneStep, nc));
                }
            } else if (oneStep == board.epRow && nc == board.epCol) {
                moves.add(new Move(r, c, oneStep, nc, Board.EMPTY, true, false));
            }
        }
    }

    private static void addPromotions(int fromR, int fromC, int toR, int toC, boolean white, List<Move> moves) {
        moves.add(new Move(fromR, fromC, toR, toC, white ? Board.WQ : Board.BQ));
        moves.add(new Move(fromR, fromC, toR, toC, white ? Board.WR : Board.BR));
        moves.add(new Move(fromR, fromC, toR, toC, white ? Board.WB : Board.BB));
        moves.add(new Move(fromR, fromC, toR, toC, white ? Board.WN : Board.BN));
    }

    private static void generateKnightMoves(Board board, int r, int c, boolean white, boolean capturesOnly, List<Move> moves) {
        for (int[] d : KNIGHT_OFFSETS) {
            int nr = r + d[0];
            int nc = c + d[1];
            if (!Board.inBounds(nr, nc)) continue;

            int target = board.squares[nr][nc];
            if ((target != Board.EMPTY && (white ? target < 0 : target > 0))
                    || (!capturesOnly && target == Board.EMPTY)) {
                moves.add(new Move(r, c, nr, nc));
            }
        }
    }

    private static void generateSlidingMoves(Board board, int r, int c, boolean white, int[][] dirs, boolean capturesOnly, List<Move> moves) {
        for (int[] d : dirs) {
            int nr = r + d[0];
            int nc = c + d[1];
            while (Board.inBounds(nr, nc)) {
                int target = board.squares[nr][nc];
                if (target == Board.EMPTY) {
                    if (!capturesOnly) {
                        moves.add(new Move(r, c, nr, nc));
                    }
                } else {
                    if (white ? target < 0 : target > 0) {
                        moves.add(new Move(r, c, nr, nc));
                    }
                    break;
                }
                nr += d[0];
                nc += d[1];
            }
        }
    }

    private static void generateKingMoves(Board board, int r, int c, boolean white, boolean capturesOnly, List<Move> moves) {
        for (int[] d : KING_OFFSETS) {
            int nr = r + d[0];
            int nc = c + d[1];
            if (!Board.inBounds(nr, nc)) continue;

            int target = board.squares[nr][nc];
            if ((target != Board.EMPTY && (white ? target < 0 : target > 0))
                    || (!capturesOnly && target == Board.EMPTY)) {
                moves.add(new Move(r, c, nr, nc));
            }
        }

        if (capturesOnly) {
            return;
        }

        if (white && r == 7 && c == 4) {
            if (board.whiteKingSide
                    && board.squares[7][5] == Board.EMPTY
                    && board.squares[7][6] == Board.EMPTY
                    && board.squares[7][7] == Board.WR
                    && !isSquareAttacked(board, 7, 4, false)
                    && !isSquareAttacked(board, 7, 5, false)
                    && !isSquareAttacked(board, 7, 6, false)) {
                moves.add(new Move(7, 4, 7, 6, Board.EMPTY, false, true));
            }
            if (board.whiteQueenSide
                    && board.squares[7][3] == Board.EMPTY
                    && board.squares[7][2] == Board.EMPTY
                    && board.squares[7][1] == Board.EMPTY
                    && board.squares[7][0] == Board.WR
                    && !isSquareAttacked(board, 7, 4, false)
                    && !isSquareAttacked(board, 7, 3, false)
                    && !isSquareAttacked(board, 7, 2, false)) {
                moves.add(new Move(7, 4, 7, 2, Board.EMPTY, false, true));
            }
        } else if (!white && r == 0 && c == 4) {
            if (board.blackKingSide
                    && board.squares[0][5] == Board.EMPTY
                    && board.squares[0][6] == Board.EMPTY
                    && board.squares[0][7] == Board.BR
                    && !isSquareAttacked(board, 0, 4, true)
                    && !isSquareAttacked(board, 0, 5, true)
                    && !isSquareAttacked(board, 0, 6, true)) {
                moves.add(new Move(0, 4, 0, 6, Board.EMPTY, false, true));
            }
            if (board.blackQueenSide
                    && board.squares[0][3] == Board.EMPTY
                    && board.squares[0][2] == Board.EMPTY
                    && board.squares[0][1] == Board.EMPTY
                    && board.squares[0][0] == Board.BR
                    && !isSquareAttacked(board, 0, 4, true)
                    && !isSquareAttacked(board, 0, 3, true)
                    && !isSquareAttacked(board, 0, 2, true)) {
                moves.add(new Move(0, 4, 0, 2, Board.EMPTY, false, true));
            }
        }
    }

    public static Board makeMove(Board board, Move move) {
        Board next = board.copy();
        int piece = next.squares[move.fromRow][move.fromCol];
        int captured = next.squares[move.toRow][move.toCol];

        next.squares[move.fromRow][move.fromCol] = Board.EMPTY;
        next.squares[move.toRow][move.toCol] = (move.promotion != Board.EMPTY) ? move.promotion : piece;

        if (move.isEnPassant) {
            next.squares[move.fromRow][move.toCol] = Board.EMPTY;
        }

        if (move.isCastling) {
            if (move.toCol == 6) {
                next.squares[move.fromRow][5] = next.squares[move.fromRow][7];
                next.squares[move.fromRow][7] = Board.EMPTY;
            } else if (move.toCol == 2) {
                next.squares[move.fromRow][3] = next.squares[move.fromRow][0];
                next.squares[move.fromRow][0] = Board.EMPTY;
            }
        }

        next.epRow = -1;
        next.epCol = -1;
        if (Math.abs(piece) == 1 && Math.abs(move.toRow - move.fromRow) == 2) {
            next.epRow = (move.fromRow + move.toRow) / 2;
            next.epCol = move.fromCol;
        }

        if (piece == Board.WK) {
            next.whiteKingSide = false;
            next.whiteQueenSide = false;
        } else if (piece == Board.BK) {
            next.blackKingSide = false;
            next.blackQueenSide = false;
        }

        if ((move.fromRow == 7 && move.fromCol == 7) || (move.toRow == 7 && move.toCol == 7)) {
            next.whiteKingSide = false;
        }
        if ((move.fromRow == 7 && move.fromCol == 0) || (move.toRow == 7 && move.toCol == 0)) {
            next.whiteQueenSide = false;
        }
        if ((move.fromRow == 0 && move.fromCol == 7) || (move.toRow == 0 && move.toCol == 7)) {
            next.blackKingSide = false;
        }
        if ((move.fromRow == 0 && move.fromCol == 0) || (move.toRow == 0 && move.toCol == 0)) {
            next.blackQueenSide = false;
        }

        if (Math.abs(piece) == 1 || captured != Board.EMPTY || move.isEnPassant) {
            next.halfMoveClock = 0;
        } else {
            next.halfMoveClock++;
        }

        if (!board.whiteToMove) {
            next.fullMoveNumber++;
        }

        next.whiteToMove = !board.whiteToMove;
        return next;
    }

    public static boolean isKingInCheck(Board board, boolean whiteKing) {
        int kingPiece = whiteKing ? Board.WK : Board.BK;
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                if (board.squares[r][c] == kingPiece) {
                    return isSquareAttacked(board, r, c, !whiteKing);
                }
            }
        }
        return false;
    }

    public static boolean isSquareAttacked(Board board, int row, int col, boolean byWhite) {
        int pawnRow = byWhite ? row + 1 : row - 1;
        int enemyPawn = byWhite ? Board.WP : Board.BP;
        if (Board.inBounds(pawnRow, col - 1) && board.squares[pawnRow][col - 1] == enemyPawn) return true;
        if (Board.inBounds(pawnRow, col + 1) && board.squares[pawnRow][col + 1] == enemyPawn) return true;

        int enemyKnight = byWhite ? Board.WN : Board.BN;
        for (int[] d : KNIGHT_OFFSETS) {
            int nr = row + d[0];
            int nc = col + d[1];
            if (Board.inBounds(nr, nc) && board.squares[nr][nc] == enemyKnight) return true;
        }

        int enemyKing = byWhite ? Board.WK : Board.BK;
        for (int[] d : KING_OFFSETS) {
            int nr = row + d[0];
            int nc = col + d[1];
            if (Board.inBounds(nr, nc) && board.squares[nr][nc] == enemyKing) return true;
        }

        int enemyBishop = byWhite ? Board.WB : Board.BB;
        int enemyQueen = byWhite ? Board.WQ : Board.BQ;
        for (int[] d : BISHOP_DIRS) {
            int nr = row + d[0];
            int nc = col + d[1];
            while (Board.inBounds(nr, nc)) {
                int p = board.squares[nr][nc];
                if (p != Board.EMPTY) {
                    if (p == enemyBishop || p == enemyQueen) return true;
                    break;
                }
                nr += d[0];
                nc += d[1];
            }
        }

        int enemyRook = byWhite ? Board.WR : Board.BR;
        for (int[] d : ROOK_DIRS) {
            int nr = row + d[0];
            int nc = col + d[1];
            while (Board.inBounds(nr, nc)) {
                int p = board.squares[nr][nc];
                if (p != Board.EMPTY) {
                    if (p == enemyRook || p == enemyQueen) return true;
                    break;
                }
                nr += d[0];
                nc += d[1];
            }
        }

        return false;
    }
}