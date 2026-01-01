package org.diversion.engine;

public class Piece {
    public static final int EMPTY_PIECE = 0;
    public static final int PAWN = 1;
    public static final int KNIGHT = 2;
    public static final int BISHOP = 3;
    public static final int ROOK = 4;
    public static final int QUEEN = 5;
    public static final int KING = 6;

    public static final int W_PAWN = Colors.WHITE | PAWN;
    public static final int W_KNIGHT = Colors.WHITE | KNIGHT;
    public static final int W_BISHOP = Colors.WHITE | BISHOP;
    public static final int W_ROOK = Colors.WHITE | ROOK;
    public static final int W_QUEEN = Colors.WHITE | QUEEN;
    public static final int W_KING = Colors.WHITE | KING;

    public static final int B_PAWN = Colors.BLACK | PAWN;
    public static final int B_KNIGHT = Colors.BLACK | KNIGHT;
    public static final int B_BISHOP = Colors.BLACK | BISHOP;
    public static final int B_ROOK = Colors.BLACK | ROOK;
    public static final int B_QUEEN = Colors.BLACK | QUEEN;
    public static final int B_KING = Colors.BLACK | KING;

    public static int type(int piece) {
        return piece & 0b111;
    }

    public static int getColor(int piece) {
        return piece & 0b11000;
    }

    public static String toString(int piece) {
        return switch (piece) {
            case W_PAWN -> "P";
            case W_KNIGHT -> "N";
            case W_BISHOP -> "B";
            case W_ROOK -> "R";
            case W_QUEEN -> "Q";
            case W_KING -> "K";
            case B_PAWN -> "p";
            case B_KNIGHT -> "n";
            case B_BISHOP -> "b";
            case B_ROOK -> "r";
            case B_QUEEN -> "q";
            case B_KING -> "k";
            default -> " ";
        };
    }
}