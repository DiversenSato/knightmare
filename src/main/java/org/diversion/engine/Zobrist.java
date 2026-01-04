package org.diversion.engine;

import java.util.Random;

public class Zobrist {
    public static final long[] zobristCodes = new long[781];
    public static final int colorToMoveHashCodeIndex = 768;

    static {
        Random rand = new Random();

        for (int i = 0; i < zobristCodes.length; i++) {
            zobristCodes[i] = rand.nextLong();
        }
    }

    public static long fenToHash(String fen) {
        Board board = new Board(fen);
        return board.getHash();
    }
}
