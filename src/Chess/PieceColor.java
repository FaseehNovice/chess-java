/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Enum.java to edit this template
 */
package Chess;

/**
 *
 * @author EDEN COMPUTERS
 */
public enum PieceColor {
    WHITE_PIECE,
    BLACK_PIECE,
    NONE_PIECE;

    public PieceColor opposite() {
        if (this == WHITE_PIECE) return BLACK_PIECE;
        if (this == BLACK_PIECE) return WHITE_PIECE;
        return NONE_PIECE;
    }
}