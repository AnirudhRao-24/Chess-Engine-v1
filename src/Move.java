public class Move {
    public final int fromRow;
    public final int fromCol;
    public final int toRow;
    public final int toCol;
    public final int promotion;
    public final boolean isEnPassant;
    public final boolean isCastling;

    public Move(int fromRow, int fromCol, int toRow, int toCol) {
        this(fromRow, fromCol, toRow, toCol, Board.EMPTY, false, false);
    }

    public Move(int fromRow, int fromCol, int toRow, int toCol, int promotion) {
        this(fromRow, fromCol, toRow, toCol, promotion, false, false);
    }

    public Move(int fromRow, int fromCol, int toRow, int toCol, int promotion, boolean isEnPassant, boolean isCastling) {
        this.fromRow = fromRow;
        this.fromCol = fromCol;
        this.toRow = toRow;
        this.toCol = toCol;
        this.promotion = promotion;
        this.isEnPassant = isEnPassant;
        this.isCastling = isCastling;
    }

    public String toUci() {
        String uci = Board.squareToString(fromRow, fromCol) + Board.squareToString(toRow, toCol);
        if (promotion != Board.EMPTY) {
            char p = switch (Math.abs(promotion)) {
                case Board.WQ -> 'q';
                case Board.WR -> 'r';
                case Board.WB -> 'b';
                case Board.WN -> 'n';
                default -> ' ';
            };
            if (p != ' ') {
                uci += p;
            }
        }
        return uci;
    }

    @Override
    public String toString() {
        return toUci();
    }
}