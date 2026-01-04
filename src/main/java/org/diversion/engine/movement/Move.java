package org.diversion.engine.movement;

import static org.diversion.engine.Piece.*;

public class Move {
    public static short create(int from, int to) {
        return Move.create(from, to, MoveFlags.QUIET);
    }
    public static short create(int from, int to, int moveFlags) {
        return (short) ((from & 0b111111) + ((to & 0b111111) << 6) + ((moveFlags & 0b1111) << 12));
    }

    public static int fromIndex(int move) {
        return move & 0b111111;
    }
    public static int toIndex(int move) {
        return move >>> 6 & 0b111111;
    }
    public static boolean isPromotion(int move) {
        return (move >>> 12 & 8) == 8;
    }
    public static int promotionType(int move) {
        return (move >>> 12 & 0b11) + 2;
    }
    public static boolean isEnPassant(int move) {
        return (move >>> 12 & 0b1111) == MoveFlags.EN_PASSANT_CAPTURE;
    }

    public static boolean isCapture(int move) {
        return (move >>> 12 & MoveFlags.CAPTURE) == MoveFlags.CAPTURE;
    }

    public static boolean isCastling(int move) {
        int flags = move >>> 12 & 0b1111;
        return flags == MoveFlags.KING_CASTLE || flags == MoveFlags.QUEEN_CASTLE;
    }

    public static String toString(int move) {
        int fromIndex = Move.fromIndex(move);
        int toIndex = Move.toIndex(move);
        int promotionPiece = Move.promotionType(move);

        char fromFile = (char) ((fromIndex % 8) + 'a');
        int fromRank = fromIndex / 8 + 1;
        char toFile = (char) ((toIndex % 8) + 'a');
        int toRank = toIndex / 8 + 1;

        StringBuilder builder = new StringBuilder();

        builder.append(fromFile);
        builder.append(fromRank);

        builder.append(toFile);
        builder.append(toRank);

        if (isPromotion(move)) {
            builder.append(switch (promotionPiece) {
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
