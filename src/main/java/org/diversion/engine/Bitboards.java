package org.diversion.engine;

public class Bitboards {
    public static final long FILE_A = 0x0101010101010101L;
    public static final long FILE_H = 0x8080808080808080L;

    public static final long RANK_1 = 0xFFL;
    public static final long RANK_2 = 0xFFL << 8;
    public static final long RANK_3 = 0xFFL << 8 * 2;
    public static final long RANK_4 = 0xFFL << 8 * 3;
    public static final long RANK_5 = 0xFFL << 8 * 4;
    public static final long RANK_6 = 0xFFL << 8 * 5;
    public static final long RANK_7 = 0xFFL << 8 * 6;
    public static final long RANK_8 = 0xFFL << 8 * 7;

    public static long leftShift(long bitboard, int amount) {
        if (amount >= 0) {
            return bitboard << amount;
        }

        return bitboard >>> -amount;
    }

    public static void printBitboard(long bitboard) {
        StringBuilder builder = new StringBuilder();
        builder.append("+---+---+---+---+---+---+---+---+\n");
        for (int rank = 7; rank >= 0; rank--) {
            builder.append("|");
            for (int file = 0; file < 8; file++) {
                int index = file + rank * 8;
                if ((bitboard & (1L << index)) != 0) {
                    builder.append(" X |");
                } else {
                    builder.append("   |");
                }
            }
            builder.append("\n+---+---+---+---+---+---+---+---+");
            if (rank > 0) builder.append("\n");
        }
        System.out.println(builder.toString());
    }
}
