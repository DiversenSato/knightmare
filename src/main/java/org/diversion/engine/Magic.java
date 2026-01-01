package org.diversion.engine;

import java.util.Arrays;
import java.util.Random;

public class Magic {
    static final long[] bishopMasks = new long[64];
    static final long[] rookMasks = new long[64];

    static {
        for (int square = 0; square < 64; square++) {
            long mask = 0L;
            int rank = square / 8;
            int file = square % 8;

            // Rook moves along ranks
            for (int f = file + 1; f <= 6; f++) mask |= 1L << (rank * 8 + f);
            for (int f = file - 1; f >= 1; f--) mask |= 1L << (rank * 8 + f);

            // Rook moves along files
            for (int r = rank + 1; r <= 6; r++) mask |= 1L << (r * 8 + file);
            for (int r = rank - 1; r >= 1; r--) mask |= 1L << (r * 8 + file);

            rookMasks[square] = mask;
        }

        for (int square = 0; square < 64; square++) {
            long mask = 0L;
            int rank = square / 8;
            int file = square % 8;

            // Bishop moves along diagonals
            for (int r = rank + 1, f = file + 1; r <= 6 && f <= 6; r++, f++) mask |= 1L << (r * 8 + f);
            for (int r = rank + 1, f = file - 1; r <= 6 && f >= 1; r++, f--) mask |= 1L << (r * 8 + f);
            for (int r = rank - 1, f = file + 1; r >= 1 && f <= 6; r--, f++) mask |= 1L << (r * 8 + f);
            for (int r = rank - 1, f = file - 1; r >= 1 && f >= 1; r--, f--) mask |= 1L << (r * 8 + f);

            bishopMasks[square] = mask;
        }
    }

    static long generateOccupancy(int index, long mask) {
        long occupancy = 0L;
        int bitCount = Long.bitCount(mask);
        for (int i = 0; i < bitCount; i++) {
            int bitIndex = Long.numberOfTrailingZeros(mask);
            mask &= mask - 1;
            if ((index & (1 << i)) != 0) {
                occupancy |= 1L << bitIndex;
            }
        }
        return occupancy;
    }

    static long manualMoveGen(int square, long occupancy, boolean isBishop) {
        long attacks = 0L;
        int rank = square / 8;
        int file = square % 8;

        int[][] directions = isBishop
                ? new int[][]{{1, 1}, {1, -1}, {-1, 1}, {-1, -1}}
                : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

        for (int[] dir : directions) {
            int r = rank + dir[0];
            int f = file + dir[1];
            while (r >= 0 && r < 8 && f >= 0 && f < 8) {
                attacks |= 1L << (r * 8 + f);
                if ((occupancy & (1L << (r * 8 + f))) != 0) break;
                r += dir[0];
                f += dir[1];
            }
        }

        return attacks;
    }

    public static long findMagic(int square, int m, boolean isBishop) {
        long mask = isBishop ? bishopMasks[square] : rookMasks[square];
        int numPossibilities = 1 << Long.bitCount(mask);

        long[] occupancies = new long[numPossibilities];
        long[] attacks = new long[numPossibilities];
        long[] usedMagics = new long[m];

        for (int i = 0; i < numPossibilities; i++) {
            occupancies[i] = generateOccupancy(i, mask);
            attacks[i] = manualMoveGen(square, occupancies[i], isBishop);
        }

        Random random = new Random();
        while (true) {
            long magic = random.nextLong() & random.nextLong() & random.nextLong();
            if (Long.bitCount((mask * magic) & 0xFF00000000000000L) < 6) continue;

            Arrays.fill(usedMagics, 0L);
            boolean fail = false;

            for (int i = 0; i < numPossibilities; i++) {
                int index = (int) ((occupancies[i] * magic) >>> (64 - m));
                if (index >= m) {
                    fail = true;
                    break;
                } else if (usedMagics[index] == 0L) {
                    usedMagics[index] = attacks[i];
                } else if (usedMagics[index] != attacks[i]) {
                    fail = true;
                    break;
                }
            }

            if (!fail) return magic;
        }
    }
}
