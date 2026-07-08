import Chess.Piece;
import Chess.PieceColor;
import Chess.PieceType;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;

/**
 * BoardPanel: owns rendering and input handling.
 */
public class BoardPanel extends JPanel implements MouseListener, MouseMotionListener {

    static final int TILE_SIZE = 80;
    static final int SIDEBAR_WIDTH = 240;

    // ------------------- Colors -----------------------
    static final Color TILE_LIGHT = new Color(0xEE, 0xEE, 0xD2);
    static final Color TILE_DARK = new Color(0x76, 0x96, 0x56);
    static final Color MOVE_CIRCLE_COLOR = new Color(0x25, 0x25, 0x25, 128);
    static final Color CHECK_COLOR = new Color(0xFF, 0x00, 0x00, 153);
    static final Color SELECTED_TILE = new Color(0xFF, 0xFF, 0x00, 102);
    static final Color BG_COLOR = new Color(0x18, 0x18, 0x18);
    static final Color SIDEBAR_BG = new Color(0x25, 0x25, 0x25);
    static final Color SIDEBAR_BORDER = new Color(0x33, 0x33, 0x33);
    static final Color ACCENT = new Color(0x69, 0x92, 0x3E);
    static final Color RAYWHITE = new Color(245, 245, 245);
    static final Color CARD_DARK = new Color(0x38, 0x38, 0x38);
    static final Color RESBOX_BG = new Color(0x20, 0x20, 0x20);

    private static final PieceType[] PROMOTION_OPTIONS = {PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT};

    private final ChessBoard chessBoard;

    // -------------------- View-only interaction state --------------------
    private int selectedRow = -1, selectedCol = -1;
    private Rectangle playAgainBtn = null;
    private final Rectangle[] promotionSlots = new Rectangle[4];
    private Point mousePos = new Point(-1, -1);

    private final long startTime = System.nanoTime();
    private final Timer timer;

    public BoardPanel(ChessBoard chessBoard) {
        this.chessBoard = chessBoard;

        setPreferredSize(new Dimension(ChessBoard.BOARD_SIZE * TILE_SIZE + SIDEBAR_WIDTH, ChessBoard.BOARD_SIZE * TILE_SIZE));
        setBackground(BG_COLOR);
        addMouseListener(this);
        addMouseMotionListener(this);

        // Drives the ~60 FPS redraw loop, mirroring SetTargetFPS(60) in the original.
        timer = new Timer(16, e -> repaint());
        timer.start();
    }
    
    //----------------- RENDERING -----------------------

    @Override
    protected void paintComponent(Graphics g){
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        drawBoard(g2);
        drawPieces(g2);
        drawSidebar(g2);
        drawPromotionMenu(g2);

        if(chessBoard.isGameOver()){
            drawGameOver(g2);
        }
    }

    /**
     * Renders the chess board with selection highlights.
     * Draws 64 squares with alternating colors and visual feedback for:
     * Selected square (yellow highlight)
     */
    private void drawBoard(Graphics2D g2) {
        for (int r = 0; r < ChessBoard.BOARD_SIZE; r++) {
            for (int c = 0; c < ChessBoard.BOARD_SIZE; c++) {
                Color sq = ((r + c) % 2 == 0) ? TILE_LIGHT : TILE_DARK;
                g2.setColor(sq);
                g2.fillRect(c * TILE_SIZE, r * TILE_SIZE, TILE_SIZE, TILE_SIZE);

                if (selectedRow != -1 && chessBoard.isSafeMove(selectedRow, selectedCol, r, c)) {
                    g2.setColor(MOVE_CIRCLE_COLOR);
                    int cx = c * TILE_SIZE + TILE_SIZE / 2;
                    int cy = r * TILE_SIZE + TILE_SIZE / 2;
                    if (chessBoard.getPiece(r, c).getType() == PieceType.EMPTY) {
                        g2.fillOval(cx - 10, cy - 10, 20, 20);
                    } else {
                        int rad = TILE_SIZE / 2 - 5;
                        g2.setStroke(new BasicStroke(3f));
                        g2.drawOval(cx - rad, cy - rad, rad * 2, rad * 2);
                    }
                }

                if (r == selectedRow && c == selectedCol) {
                    g2.setColor(SELECTED_TILE);
                    g2.fillRect(c * TILE_SIZE, r * TILE_SIZE, TILE_SIZE, TILE_SIZE);
                }
            }
        }
    }

    /**
     * Renders all pieces on the board using Unicode chess glyphs.
     * Includes special highlighting for kings in check.
     */
    private void drawPieces(Graphics2D g2) {
        boolean wCheck = chessBoard.isInCheck(PieceColor.WHITE_PIECE);
        boolean bCheck = chessBoard.isInCheck(PieceColor.BLACK_PIECE);

        Font pieceFont = new Font("Serif", Font.PLAIN, (int) (TILE_SIZE * 0.8));
        g2.setFont(pieceFont);
        FontMetrics fm = g2.getFontMetrics();

        for (int r = 0; r < ChessBoard.BOARD_SIZE; r++) {
            for (int c = 0; c < ChessBoard.BOARD_SIZE; c++) {
                Piece p = chessBoard.getPiece(r, c);
                if (p.getType() == PieceType.EMPTY) continue;

                if (p.getType() == PieceType.KING) {
                    if ((p.getColor() == PieceColor.WHITE_PIECE && wCheck) ||
                        (p.getColor() == PieceColor.BLACK_PIECE && bCheck)) {
                        g2.setColor(CHECK_COLOR);
                        g2.fillRect(c * TILE_SIZE, r * TILE_SIZE, TILE_SIZE, TILE_SIZE);
                    }
                }

                String glyph = glyphFor(p);
                int tx = c * TILE_SIZE + (TILE_SIZE - fm.stringWidth(glyph)) / 2;
                int ty = r * TILE_SIZE + (TILE_SIZE - fm.getHeight()) / 2 + fm.getAscent();

                // Slight outline so white pieces stay visible on light tiles.
                g2.setColor(p.getColor() == PieceColor.WHITE_PIECE ? Color.BLACK : Color.WHITE);
                g2.drawString(glyph, tx + 1, ty + 1);
                g2.setColor(p.getColor() == PieceColor.WHITE_PIECE ? RAYWHITE : Color.BLACK);
                g2.drawString(glyph, tx, ty);
            }
        }
    }

    private String glyphFor(Piece p) {
        boolean white = p.getColor() == PieceColor.WHITE_PIECE;
        switch (p.getType()) {
            case KING: return white ? "\u2654" : "\u265A";
            case QUEEN: return white ? "\u2655" : "\u265B";
            case ROOK: return white ? "\u2656" : "\u265C";
            case BISHOP: return white ? "\u2657" : "\u265D";
            case KNIGHT: return white ? "\u2658" : "\u265E";
            case PAWN: return white ? "\u2659" : "\u265F";
            default: return "";
        }
    }

    /** Draws the side panel: title, current-turn card, check indicator, and controls help. */
    private void drawSidebar(Graphics2D g2) {
        int sideX = ChessBoard.BOARD_SIZE * TILE_SIZE;

        g2.setColor(SIDEBAR_BG);
        g2.fillRect(sideX, 0, SIDEBAR_WIDTH, ChessBoard.BOARD_SIZE * TILE_SIZE);
        g2.setColor(SIDEBAR_BORDER);
        g2.fillRect(sideX, 0, 5, ChessBoard.BOARD_SIZE * TILE_SIZE);

        g2.setColor(ACCENT);
        g2.setFont(new Font("SansSerif", Font.BOLD, 22));
        g2.drawString("PROJECT CHESS", sideX + 30, 30 + 18);

        g2.setColor(Color.DARK_GRAY);
        g2.fillRect(sideX + 40, 60, 140, 2);

        g2.setColor(Color.LIGHT_GRAY);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g2.drawString("CURRENT MOVE", sideX + 30, 100 + 10);

        PieceColor turn = chessBoard.getTurn();
        Color cardColor = (turn == PieceColor.WHITE_PIECE) ? RAYWHITE : CARD_DARK;
        Color textColor = (turn == PieceColor.WHITE_PIECE) ? Color.BLACK : RAYWHITE;

        g2.setColor(new Color(0, 0, 0, 76));
        fillRoundRect(g2, sideX + 25, 125, 190, 80, 20);
        g2.setColor(cardColor);
        fillRoundRect(g2, sideX + 20, 120, 190, 80, 20);

        String turnText = (turn == PieceColor.WHITE_PIECE) ? "WHITE" : "BLACK";
        g2.setFont(new Font("SansSerif", Font.BOLD, 28));
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(turnText);
        g2.setColor(textColor);
        g2.drawString(turnText, sideX + 20 + (190 - tw) / 2, 145 + 28);

        if (chessBoard.isInCheck(turn)) {
            double t = (System.nanoTime() - startTime) / 1e9;
            float pulse = (float) ((Math.sin(t * 10.0) * 0.5) + 0.5);
            g2.setColor(new Color(1f, 0f, 0f, 0.2f + pulse * 0.3f));
            fillRoundRect(g2, sideX + 50, 215, 130, 30, 15);
            g2.setColor(Color.RED);
            g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
            g2.drawString("KING IN CHECK", sideX + 65, 224 + 9);
        }

        if (!chessBoard.isGameOver()) {
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.PLAIN, 14));
            g2.drawString("L-Click: Select/Move", sideX + 35, ChessBoard.BOARD_SIZE * TILE_SIZE - 60 + 10);
            g2.drawString("R-Click: Deselect", sideX + 45, ChessBoard.BOARD_SIZE * TILE_SIZE - 40 + 10);
        }
    }

    /** Draws the game-over overlay with the result and a "Play Again" button. */
    private void drawGameOver(Graphics2D g2) {
        int sideX = ChessBoard.BOARD_SIZE * TILE_SIZE;

        g2.setColor(new Color(0, 0, 0, 153));
        g2.fillRect(0, 0, getWidth(), getHeight());

        Rectangle resBox = new Rectangle(sideX - 450, 200, 400, 200);
        g2.setColor(RESBOX_BG);
        fillRoundRect(g2, resBox.x, resBox.y, resBox.width, resBox.height, 20);
        g2.setColor(TILE_DARK);
        g2.setStroke(new BasicStroke(2f));
        drawRoundRectOutline(g2, resBox.x, resBox.y, resBox.width, resBox.height, 20);

        g2.setColor(TILE_DARK);
        g2.setFont(new Font("SansSerif", Font.BOLD, 30));
        g2.drawString("GAME OVER", resBox.x + 110, resBox.y + 30 + 24);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 20));
        FontMetrics fm = g2.getFontMetrics();
        String result = chessBoard.getGameResult();
        int resW = fm.stringWidth(result);
        g2.setColor(RAYWHITE);
        g2.drawString(result, resBox.x + (400 - resW) / 2, resBox.y + 80 + 16);

        playAgainBtn = new Rectangle(resBox.x + 100, resBox.y + 130, 200, 45);
        boolean hover = playAgainBtn.contains(mousePos);
        g2.setColor(hover ? TILE_DARK : Color.DARK_GRAY);
        fillRoundRect(g2, playAgainBtn.x, playAgainBtn.y, playAgainBtn.width, playAgainBtn.height, 15);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 18));
        g2.setColor(hover ? Color.BLACK : RAYWHITE);
        g2.drawString("PLAY AGAIN", playAgainBtn.x + 45, playAgainBtn.y + 12 + 16);
    }

    /** Draws the pawn promotion choice overlay. */
    private void drawPromotionMenu(Graphics2D g2) {
        if (!chessBoard.isPromotionActive()) return;

        g2.setColor(new Color(0, 0, 0, 153));
        g2.fillRect(0, 0, getWidth(), getHeight());

        Rectangle box = new Rectangle( ChessBoard.BOARD_SIZE * TILE_SIZE / 2 - 160, ChessBoard.BOARD_SIZE * TILE_SIZE / 2 - 60, 320, 120);

        g2.setColor(RESBOX_BG);
        fillRoundRect(g2, box.x, box.y, box.width, box.height, 20);
        g2.setColor(RAYWHITE);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 20));
        g2.drawString("Choose Promotion", box.x + 50, box.y + 10 + 18);

        Font glyphFont = new Font("Serif", Font.PLAIN, 40);
        g2.setFont(glyphFont);
        FontMetrics fm = g2.getFontMetrics();

        PieceColor promotionColor = chessBoard.getPromotionColor();

        for (int i = 0; i < 4; i++) {
            Rectangle slot = new Rectangle(box.x + 20 + i * 70, box.y + 50, 60, 60);
            promotionSlots[i] = slot;

            g2.setColor(Color.DARK_GRAY);
            fillRoundRect(g2, slot.x, slot.y, slot.width, slot.height, 12);

            Piece preview = new Piece(PROMOTION_OPTIONS[i], promotionColor, true, false);
            String glyph = glyphFor(preview);
            int tx = slot.x + (slot.width - fm.stringWidth(glyph)) / 2;
            int ty = slot.y + (slot.height - fm.getHeight()) / 2 + fm.getAscent();
            g2.setColor(promotionColor == PieceColor.WHITE_PIECE ? RAYWHITE : Color.BLACK);
            g2.drawString(glyph, tx, ty);
        }
    }

    private void fillRoundRect(Graphics2D g2, int x, int y, int w, int h, int arc) {
        g2.fill(new RoundRectangle2D.Float(x, y, w, h, arc, arc));
    }

    private void drawRoundRectOutline(Graphics2D g2, int x, int y, int w, int h, int arc) {
        g2.draw(new RoundRectangle2D.Float(x, y, w, h, arc, arc));
    }

    // ------------------ Input Handling -------------------
    @Override
    public void mousePressed(MouseEvent e) {
        if (chessBoard.isPromotionActive()) {
            handlePromotionClick(e.getPoint());
            repaint();
            return;
        }

        if (chessBoard.isGameOver()) {
            if (SwingUtilities.isLeftMouseButton(e) && playAgainBtn != null && playAgainBtn.contains(e.getPoint())) {
                chessBoard.initBoard();
                selectedRow = -1;
            }
            repaint();
            return;
        }

        if (SwingUtilities.isRightMouseButton(e)) {
            selectedRow = -1;
            repaint();
            return;
        }

        if (SwingUtilities.isLeftMouseButton(e)) {
            int col = e.getX() / TILE_SIZE;
            int row = e.getY() / TILE_SIZE;

            if (col >= ChessBoard.BOARD_SIZE || row >= ChessBoard.BOARD_SIZE || col < 0 || row < 0) {
                selectedRow = -1;
                repaint();
                return;
            }

            PieceColor turn = chessBoard.getTurn();

            if (selectedRow == -1) {
                if (chessBoard.getPiece(row, col).getColor() == turn) {
                    selectedRow = row;
                    selectedCol = col;
                }
            } else {
                if (chessBoard.getPiece(row, col).getColor() == turn) {
                    selectedRow = row;
                    selectedCol = col;
                } else {
                    if (chessBoard.attemptMove(selectedRow, selectedCol, row, col)) {
                        selectedRow = -1;
                    } else {
                        selectedRow = -1;
                    }
                }
            }
        }
        repaint();
    }

    private void handlePromotionClick(Point p) {
        for (int i = 0; i < 4; i++) {
            if (promotionSlots[i] != null && promotionSlots[i].contains(p)) {
                chessBoard.applyPromotion(PROMOTION_OPTIONS[i]);
                return;
            }
        }
    }

    @Override public void mouseMoved(MouseEvent e) { mousePos = e.getPoint(); repaint(); }
    @Override public void mouseDragged(MouseEvent e) { mousePos = e.getPoint(); }
    @Override public void mouseClicked(MouseEvent e) {}
    @Override public void mouseReleased(MouseEvent e) {}
    @Override public void mouseEntered(MouseEvent e) {}
    @Override public void mouseExited(MouseEvent e) {}
}
