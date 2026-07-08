/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Chess;

/**
 *
 * @author EDEN COMPUTERS
 */
public class Piece {

    private PieceType type;
    private final PieceColor color;
    private boolean moved;
    private boolean enPassant;

    public Piece(PieceType type, PieceColor color, boolean moved, boolean enPassant) {
        this.type = type;
        this.color = color;
        this.moved = moved;
        this.enPassant = enPassant;
    }

    public static Piece empty() {
        return new Piece(PieceType.EMPTY, PieceColor.NONE_PIECE, false, false);
    }

    public PieceType getType() {
        return type;
    }

    public void setType(PieceType type) {
        this.type = type;
    }

    public PieceColor getColor() {
        return color;
    }

    public boolean hasMoved() {
        return moved;
    }

    public void setMoved(boolean moved) {
        this.moved = moved;
    }

    public boolean isEnPassant() {
        return enPassant;
    }

    public void setEnPassant(boolean enPassant) {
        this.enPassant = enPassant;
    }
}
