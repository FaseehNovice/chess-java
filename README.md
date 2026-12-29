# Chess (Java)

A two-player chess game with a desktop GUI, built with Java Swing.

## Features

- Legal move generation for every piece
- Check detection
- A pawn promotion menu
- A sidebar showing game info
- Click or drag pieces to move them

## Structure

- `src/Chess.java`: entry point and window
- `src/ChessBoard.java`: board state and rules
- `src/BoardPanel.java`: drawing and mouse input
- `src/Chess/`: the `Piece`, `PieceType` and `PieceColor` model

## Running

Open the project in NetBeans and run `Chess`, or run:

```bash
cd src
javac Chess.java
java Chess
```
