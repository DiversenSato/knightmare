package org.diversion.engine;

import static org.diversion.engine.Piece.*;

public class Move {
    public static int create(int from, int to, int moved) {
        return Move.create(from, to, moved, EMPTY_PIECE, EMPTY_PIECE, false);
    }
    public static int create(int from, int to, int moved, int capturedPiece) {
        return Move.create(from, to, moved, capturedPiece, EMPTY_PIECE, false);
    }
    public static int create(int from, int to, int moved, int captured, int promo, boolean isEnPassant) {
        return (from & 0b111111) + ((to & 0b111111) << 6) + ((moved & 0b111) << 12) + ((captured & 0b111) << 15) + ((promo & 0b111) << 18) + ((isEnPassant ? 1 : 0) << 21);
    }

    public static int fromIndex(int move) {
        return move & 0b111111;
    }
    public static int toIndex(int move) {
        return move >> 6 & 0b111111;
    }
    public static int movedType(int move) {
        return move >> 12 & 0b111;
    }
    public static int capturedType(int move) {
        return move >> 15 & 0b111;
    }
    public static int promotionType(int move) {
        return move >> 18 & 0b111;
    }
    public static boolean isEnPassant(int move) {
        return (move >> 21 & 1) == 1;
    }

    public static boolean isCapture(int move) {
        return Move.capturedType(move) != 0;
    }

    public static boolean isCastling(int move) {
        return Move.movedType(move) == KING && Math.abs(Move.fromIndex(move) - Move.toIndex(move)) == 2;
    }

    public static String toString(int move) {
        return toString(move, false);
    }

    public static String toString(int move, boolean longForm) {
        int fromIndex = Move.fromIndex(move);
        int toIndex = Move.toIndex(move);
        int promotionPiece = Move.promotionType(move);

        char fromFile = (char) ((fromIndex % 8) + 'a');
        int fromRank = fromIndex / 8 + 1;
        char toFile = (char) ((toIndex % 8) + 'a');
        int toRank = toIndex / 8 + 1;

        StringBuilder builder = new StringBuilder();
        if (longForm) {
            builder.append(switch (Move.movedType(move)) {
                case QUEEN -> "Q";
                case ROOK -> "R";
                case BISHOP -> "B";
                case KNIGHT -> "N";
                case KING -> "K";
                default -> "";
            });
        }

        builder.append(fromFile);
        builder.append(fromRank);
        if (Move.capturedType(move) != EMPTY_PIECE && longForm) {
            builder.append("x");
            builder.append(switch (Move.capturedType(move)) {
                case QUEEN -> "Q";
                case ROOK -> "R";
                case BISHOP -> "B";
                case KNIGHT -> "N";
                case KING -> "K";
                default -> "";
            });
        }
        builder.append(toFile);
        builder.append(toRank);

        if (promotionPiece != 0) {
            builder.append(switch (promotionPiece & 0b111) {
                case QUEEN -> "q";
                case ROOK -> "r";
                case BISHOP -> "b";
                case KNIGHT -> "n";
                default -> "";
            });
        }

        return builder.toString();
    }
}
