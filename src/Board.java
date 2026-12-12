public class Board {
    public static final int EMPTY = 0;
    public static final int WP = 1, WN = 2, WB = 3, WR = 4, WQ = 5, WK = 6;
    public static final int BP = -1, BN = -2, BB = -3, BR = -4, BQ = -5, BK = -6;

    public static final String START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";

    public int[][] squares = new int[8][8];
    public boolean whiteToMove = true;
    public boolean whiteKingSide = true;
    public boolean whiteQueenSide = true;
    public boolean blackKingSide = true;
    public boolean blackQueenSide = true;
    public int epRow = -1;
    public int epCol = -1;
    public int halfMoveClock = 0;
    public int fullMoveNumber = 1;

    public Board() {
        loadFen(START_FEN);
    }

    private Board(boolean empty) {
    }

    public void clear() {
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                squares[r][c] = EMPTY;
            }
        }
        whiteToMove = true;
        whiteKingSide = false;
        whiteQueenSide = false;
        blackKingSide = false;
        blackQueenSide = false;
        epRow = -1;
        epCol = -1;
        halfMoveClock = 0;
        fullMoveNumber = 1;
    }

    public void loadFen(String fen) {
        clear();
        String[] parts = fen.trim().split("\\s+");

        int row = 0;
        int col = 0;
        for (int i = 0; i < parts[0].length(); i++) {
            char ch = parts[0].charAt(i);
            if (ch == '/') {
                row++;
                col = 0;
            } else if (ch >= '1' && ch <= '8') {
                col += ch - '0';
            } else {
                squares[row][col] = charToPiece(ch);
                col++;
            }
        }

        if (parts.length > 1) {
            whiteToMove = parts[1].equals("w");
        }

        if (parts.length > 2 && !parts[2].equals("-")) {
            whiteKingSide = parts[2].indexOf('K') >= 0;
            whiteQueenSide = parts[2].indexOf('Q') >= 0;
            blackKingSide = parts[2].indexOf('k') >= 0;
            blackQueenSide = parts[2].indexOf('q') >= 0;
        }

        if (parts.length > 3 && !parts[3].equals("-")) {
            epCol = parts[3].charAt(0) - 'a';
            epRow = 8 - (parts[3].charAt(1) - '0');
        }

        if (parts.length > 4) {
            halfMoveClock = Integer.parseInt(parts[4]);
        }

        if (parts.length > 5) {
            fullMoveNumber = Integer.parseInt(parts[5]);
        }
    }

    public Board copy() {
        Board clone = new Board(true);
        for (int r = 0; r < 8; r++) {
            System.arraycopy(this.squares[r], 0, clone.squares[r], 0, 8);
        }
        clone.whiteToMove = this.whiteToMove;
        clone.whiteKingSide = this.whiteKingSide;
        clone.whiteQueenSide = this.whiteQueenSide;
        clone.blackKingSide = this.blackKingSide;
        clone.blackQueenSide = this.blackQueenSide;
        clone.epRow = this.epRow;
        clone.epCol = this.epCol;
        clone.halfMoveClock = this.halfMoveClock;
        clone.fullMoveNumber = this.fullMoveNumber;
        return clone;
    }

    public static boolean inBounds(int row, int col) {
        return row >= 0 && row < 8 && col >= 0 && col < 8;
    }

    public static String squareToString(int row, int col) {
        return "" + (char) ('a' + col) + (8 - row);
    }

    public static int charToPiece(char ch) {
        return switch (ch) {
            case 'P' -> WP;
            case 'N' -> WN;
            case 'B' -> WB;
            case 'R' -> WR;
            case 'Q' -> WQ;
            case 'K' -> WK;
            case 'p' -> BP;
            case 'n' -> BN;
            case 'b' -> BB;
            case 'r' -> BR;
            case 'q' -> BQ;
            case 'k' -> BK;
            default -> EMPTY;
        };
    }

    public static char pieceToChar(int piece) {
        return switch (piece) {
            case WP -> 'P';
            case WN -> 'N';
            case WB -> 'B';
            case WR -> 'R';
            case WQ -> 'Q';
            case WK -> 'K';
            case BP -> 'p';
            case BN -> 'n';
            case BB -> 'b';
            case BR -> 'r';
            case BQ -> 'q';
            case BK -> 'k';
            default -> '.';
        };
    }

    public void print() {
        for (int r = 0; r < 8; r++) {
            System.out.print((8 - r) + "  ");
            for (int c = 0; c < 8; c++) {
                System.out.print(pieceToChar(squares[r][c]) + " ");
            }
            System.out.println();
        }
        System.out.println("\n   a b c d e f g h");

        StringBuilder castling = new StringBuilder();
        if (whiteKingSide) castling.append('K');
        if (whiteQueenSide) castling.append('Q');
        if (blackKingSide) castling.append('k');
        if (blackQueenSide) castling.append('q');
        if (castling.isEmpty()) castling.append('-');

        String ep = (epRow != -1) ? squareToString(epRow, epCol) : "-";
        System.out.printf("Turn: %s | Castling: %s | EP: %s | Halfmove: %d | Fullmove: %d%n%n",
                whiteToMove ? "White" : "Black", castling, ep, halfMoveClock, fullMoveNumber);
    }
}