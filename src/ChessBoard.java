
import Chess.Piece;
import Chess.PieceColor;
import Chess.PieceType;

/**
 * ChessBoard: owns the 8x8 board state and all chess rule logic
 * (validation, movement, check/checkmate/stalemate detection, en passant,
 * castling, and promotion).
 */
public class ChessBoard {

    public static final int BOARD_SIZE = 8;

    private final Piece[][] board;

    private PieceColor turn = PieceColor.WHITE_PIECE;
    private boolean gameOver = false;
    private String gameResult = "";

    private boolean promotionActive = false;
    private int promotionRow = -1;
    private int promotionCol = -1;
    private PieceColor promotionColor = PieceColor.NONE_PIECE;

    // En passant tracking
    private int enPassantTargetRow = -1;
    private int enPassantTargetCol = -1;
    private PieceColor enPassantPawnColor = PieceColor.NONE_PIECE;

    public ChessBoard() {
        this.board = new Piece[BOARD_SIZE][BOARD_SIZE];
        initBoard();
    }
    
    /**
     * Sets up the standard chess starting position and resets all game
     * state (turn, game-over flags, en passant tracking).
     *
     * Chess board layout:
     *  0 | r n b q k b n r
     *  1 | p p p p p p p p
     *  2 |
     *  3 |
     *  4 |
     *  5 |
     *  6 | P P P P P P P P
     *  7 | R N B Q K B N R
     */
    public void initBoard() {
        for (int r = 0; r < BOARD_SIZE; r++)
            for (int c = 0; c < BOARD_SIZE; c++)
                board[r][c] = Piece.empty();

        board[0][0] = new Piece(PieceType.ROOK, PieceColor.BLACK_PIECE, false, false);
        board[0][1] = new Piece(PieceType.KNIGHT, PieceColor.BLACK_PIECE, false, false);
        board[0][2] = new Piece(PieceType.BISHOP, PieceColor.BLACK_PIECE, false, false);
        board[0][3] = new Piece(PieceType.QUEEN, PieceColor.BLACK_PIECE, false, false);
        board[0][4] = new Piece(PieceType.KING, PieceColor.BLACK_PIECE, false, false);
        board[0][5] = new Piece(PieceType.BISHOP, PieceColor.BLACK_PIECE, false, false);
        board[0][6] = new Piece(PieceType.KNIGHT, PieceColor.BLACK_PIECE, false, false);
        board[0][7] = new Piece(PieceType.ROOK, PieceColor.BLACK_PIECE, false, false);

        for (int c = 0; c < 8; c++)
            board[1][c] = new Piece(PieceType.PAWN, PieceColor.BLACK_PIECE, false, false);

        for (int c = 0; c < 8; c++)
            board[6][c] = new Piece(PieceType.PAWN, PieceColor.WHITE_PIECE, false, false);

        board[7][0] = new Piece(PieceType.ROOK, PieceColor.WHITE_PIECE, false, false);
        board[7][1] = new Piece(PieceType.KNIGHT, PieceColor.WHITE_PIECE, false, false);
        board[7][2] = new Piece(PieceType.BISHOP, PieceColor.WHITE_PIECE, false, false);
        board[7][3] = new Piece(PieceType.QUEEN, PieceColor.WHITE_PIECE, false, false);
        board[7][4] = new Piece(PieceType.KING, PieceColor.WHITE_PIECE, false, false);
        board[7][5] = new Piece(PieceType.BISHOP, PieceColor.WHITE_PIECE, false, false);
        board[7][6] = new Piece(PieceType.KNIGHT, PieceColor.WHITE_PIECE, false, false);
        board[7][7] = new Piece(PieceType.ROOK, PieceColor.WHITE_PIECE, false, false);

        turn = PieceColor.WHITE_PIECE;
        gameOver = false;
        gameResult = "";
        promotionActive = false;
        promotionRow = -1;
        promotionCol = -1;
        promotionColor = PieceColor.NONE_PIECE;

        resetEnPassant();
    }

    // ----------------- Getters ----------------------
    public Piece getPiece(int row, int col) {
        return board[row][col];
    }

    public PieceColor getTurn() {
        return turn;
    }

    public boolean isGameOver() {
        return gameOver;
    }

    public String getGameResult() {
        return gameResult;
    }

    public boolean isPromotionActive() {
        return promotionActive;
    }

    public int getPromotionRow() {
        return promotionRow;
    }

    public int getPromotionCol() {
        return promotionCol;
    }

    public PieceColor getPromotionColor() {
        return promotionColor;
    }

    /**
     * Attempts to move a piece from the source square to the destination
     * square on behalf of current color
     * On success this also advances the turn and evaluates checkmate
     *
     * @return true if the move was legal and was executed
     */
    public boolean attemptMove(int sr, int sc, int dr, int dc) {
        if (!movePiece(sr, sc, dr, dc)) {
            return false;
        }

        turn = turn.opposite();

        if (isCheckmate(turn)) {
            gameOver = true;
            gameResult = "Checkmate! " + (turn == PieceColor.BLACK_PIECE ? "White" : "Black") + " Wins";
        } else if (!hasAnyValidMove(turn)) {
            gameOver = true;
            gameResult = "Stalemate! Draw";
        }

        return true;
    }

    /** Finalizes a pending pawn promotion by assigning the chosen piece type. */
    public void applyPromotion(PieceType chosen) {
        if (!promotionActive) return;
        board[promotionRow][promotionCol].setType(chosen);
        promotionActive = false;
    }

    /**
     * Validates a move according to chess piece rules (FIDE rules).
     * Performs basic validation without considering king safety.
     */
    public boolean isValidMove(int sr, int sc, int dr, int dc) {
        if (dr < 0 || dr >= BOARD_SIZE || dc < 0 || dc >= BOARD_SIZE) return false;
        if (sr == dr && sc == dc) return false;

        Piece p = board[sr][sc];
        if (board[dr][dc].getColor() == p.getColor()) return false;

        int rDiff = dr - sr;
        int cDiff = dc - sc;

        switch (p.getType()) {
            case PAWN: {
                int dir = (p.getColor() == PieceColor.WHITE_PIECE) ? -1 : 1;

                if (cDiff == 0 && rDiff == dir && board[dr][dc].getType() == PieceType.EMPTY)
                    return true;

                if (!p.hasMoved() && cDiff == 0 && rDiff == 2 * dir
                        && board[dr][dc].getType() == PieceType.EMPTY
                        && board[sr + dir][sc].getType() == PieceType.EMPTY)
                    return true;

                if (Math.abs(cDiff) == 1 && rDiff == dir) {
                    if (board[dr][dc].getType() != PieceType.EMPTY)
                        return true;

                    if (dr == enPassantTargetRow && dc == enPassantTargetCol && p.getColor() != enPassantPawnColor) {
                        int pawnRow = (p.getColor() == PieceColor.WHITE_PIECE) ? dr + 1 : dr - 1;
                        if (pawnRow >= 0 && pawnRow < BOARD_SIZE &&
                                board[pawnRow][dc].getType() == PieceType.PAWN &&
                                board[pawnRow][dc].getColor() != p.getColor()) {
                            return true;
                        }
                    }
                }
                return false;
            }

            case ROOK:
                return (sr == dr || sc == dc) && isPathClear(sr, sc, dr, dc);

            case KNIGHT:
                return (Math.abs(rDiff) == 2 && Math.abs(cDiff) == 1) || (Math.abs(rDiff) == 1 && Math.abs(cDiff) == 2);

            case BISHOP:
                return (Math.abs(rDiff) == Math.abs(cDiff)) && isPathClear(sr, sc, dr, dc);

            case QUEEN:
                return (sr == dr || sc == dc || Math.abs(rDiff) == Math.abs(cDiff)) && isPathClear(sr, sc, dr, dc);

            case KING: {
                if (Math.abs(rDiff) <= 1 && Math.abs(cDiff) <= 1) return true;

                if (!p.hasMoved() && rDiff == 0 && Math.abs(cDiff) == 2) {
                    int rookCol = (cDiff > 0) ? 7 : 0;

                    // Castling conditions:
                    // 1. Rook hasn't moved
                    // 2. Path is clear
                    // 3. King not currently in check
                    // 4. King doesn't pass through attacked squares
                    if (board[sr][rookCol].getType() == PieceType.ROOK && !board[sr][rookCol].hasMoved()
                            && isPathClear(sr, sc, sr, rookCol)) {

                        if (isInCheck(p.getColor())) return false;

                        return !testMoveForCheck(p.getColor(), sr, sc, sr, sc + (cDiff > 0 ? 1 : -1));
                    }
                }
                return false;
            }

            default:
                return false;
        }
    }

    /**
     * Executes a move with all side effects: safety check, en passant,
     * castling, promotion trigger, and board state updates.
     *
     * @return true if the move was successfully executed
     */
    public boolean movePiece(int sr, int sc, int dr, int dc) {
        if (!isValidMove(sr, sc, dr, dc)) return false;

        Piece p = board[sr][sc];

        if (testMoveForCheck(p.getColor(), sr, sc, dr, dc)) return false;

        // En passant capture handling
        boolean isEnPassantCapture = (p.getType() == PieceType.PAWN && dr == enPassantTargetRow
                && dc == enPassantTargetCol && p.getColor() != enPassantPawnColor);

        if (isEnPassantCapture) {
            int captureRow = (p.getColor() == PieceColor.WHITE_PIECE) ? dr + 1 : dr - 1;
            board[captureRow][dc] = Piece.empty();
        }

        // En passant target setting
        if (p.getType() == PieceType.PAWN && Math.abs(dr - sr) == 2) {
            enPassantTargetRow = (sr + dr) / 2;
            enPassantTargetCol = sc;
            enPassantPawnColor = p.getColor();
        } else {
            resetEnPassant();
        }

        // Pawn promotion trigger
        if (p.getType() == PieceType.PAWN &&
                ((p.getColor() == PieceColor.WHITE_PIECE && dr == 0) ||
                 (p.getColor() == PieceColor.BLACK_PIECE && dr == 7))) {
            promotionActive = true;
            promotionRow = dr;
            promotionCol = dc;
            promotionColor = p.getColor();
        }

        // Castling handling
        if (p.getType() == PieceType.KING && Math.abs(dc - sc) == 2) {
            int rookCol = (dc > sc) ? 7 : 0;
            int newRookCol = (dc > sc) ? dc - 1 : dc + 1;

            board[dr][newRookCol] = board[sr][rookCol];
            board[dr][newRookCol].setMoved(true);

            board[sr][rookCol] = Piece.empty();
        }

        // Final board update
        p.setMoved(true);
        board[dr][dc] = p;
        board[sr][sc] = Piece.empty();

        return true;
    }

    /** Determines if the specified king is in check. */
    public boolean isInCheck(PieceColor color) {
        int kr = -1, kc = -1;

        outer:
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                if (board[r][c].getType() == PieceType.KING && board[r][c].getColor() == color) {
                    kr = r;
                    kc = c;
                    break outer;
                }
            }
        }

        if (kr == -1) return false;

        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Piece p = board[r][c];

                if (p.getType() == PieceType.EMPTY || p.getColor() == color) continue;

                if (p.getType() == PieceType.PAWN) {
                    int dir = (p.getColor() == PieceColor.WHITE_PIECE) ? -1 : 1;
                    if (r + dir == kr && Math.abs(c - kc) == 1)
                        return true;
                } else if (isValidMove(r, c, kr, kc)) {
                    return true;
                }
            }
        }

        return false;
    }

    /** Checks if the given player has any legal moves. */
    public boolean hasAnyValidMove(PieceColor color) {
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                if (board[r][c].getColor() == color) {
                    for (int dr = 0; dr < 8; dr++) {
                        for (int dc = 0; dc < 8; dc++) {
                            if (isValidMove(r, c, dr, dc) && !testMoveForCheck(color, r, c, dr, dc)) {
                                return true;
                            }
                        }
                    }
                }
            }
        }
        return false;
    }

    /** Checkmate = king is in check AND has no legal moves. */
    public boolean isCheckmate(PieceColor color) {
        return isInCheck(color) && !hasAnyValidMove(color);
    }

    /** Checks if the path between two squares is unobstructed. */
    private boolean isPathClear(int sr, int sc, int dr, int dc) {
        int rs = Integer.compare(dr, sr);
        int cs = Integer.compare(dc, sc);

        int r = sr + rs, c = sc + cs;
        while (r != dr || c != dc) {
            if (board[r][c].getType() != PieceType.EMPTY)
                return false;
            r += rs;
            c += cs;
        }

        return true;
    }

    /**
     * Simulates a move to check if it would leave the king in check.
     * Uses temporary board modification to test move consequences.
     */
    private boolean testMoveForCheck(PieceColor color, int sr, int sc, int dr, int dc) {
        Piece src = board[sr][sc];
        Piece dst = board[dr][dc];
        Piece capturedPawn = Piece.empty();
        int capturedRow = -1, capturedCol = -1;

        boolean isEP = (src.getType() == PieceType.PAWN && dr == enPassantTargetRow
                && dc == enPassantTargetCol && src.getColor() != enPassantPawnColor);

        if (isEP) {
            capturedRow = (src.getColor() == PieceColor.WHITE_PIECE) ? dr + 1 : dr - 1;
            capturedCol = dc;
            capturedPawn = board[capturedRow][capturedCol];
            board[capturedRow][capturedCol] = Piece.empty();
        }

        board[dr][dc] = src;
        board[sr][sc] = Piece.empty();

        boolean inCheck = isInCheck(color);

        board[sr][sc] = src;
        board[dr][dc] = dst;

        if (isEP) {
            board[capturedRow][capturedCol] = capturedPawn;
        }

        return inCheck;
    }

    /**
     * Checks if a move from the given square to the given square would be
     * legal AND would not leave the moving side's own king in check. Used
     * by the view to decide whether to render a move indicator.
     */
    public boolean isSafeMove(int sr, int sc, int dr, int dc) {
        return isValidMove(sr, sc, dr, dc) && !testMoveForCheck(board[sr][sc].getColor(), sr, sc, dr, dc);
    }

    /** Clears en passant tracking variables. Called after each move except a pawn double-step. */
    private void resetEnPassant() {
        enPassantTargetRow = -1;
        enPassantTargetCol = -1;
        enPassantPawnColor = PieceColor.NONE_PIECE;
    }
}