import javax.swing.*;

public class Chess extends JFrame {

    public Chess() {
        super("Chess - Faseeh Ur Rehman");

        ChessBoard chessBoard = new ChessBoard();
        BoardPanel boardPanel = new BoardPanel(chessBoard);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        add(boardPanel);
        pack();
        setLocationRelativeTo(null);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Chess frame = new Chess();
            frame.setVisible(true);
        });
    }
}