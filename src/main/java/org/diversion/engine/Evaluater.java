package org.diversion.engine;

import static org.diversion.engine.Piece.*;

public class Evaluater {
    static final int PAWN_VALUE = 100;
    static final int KNIGHT_VALUE = 310;
    static final int BISHOP_VALUE = 330;
    static final int ROOK_VALUE = 500;
    static final int QUEEN_VALUE = 900;
    static final int KING_VALUE = 20000;
    private static final int TOTAL_PHASE = 24;

    static final int[] mgPawnPositionBonus = {
            0, 0, 0, 0, 0, 0, 0, 0,
            70, 70, 70, 70, 70, 70, 70, 70,
            60, 60, 60, 60, 60, 60, 60, 60,
            50, 50, 50, 50, 50, 50, 50, 50,
            20, 25, 30, 40, 41, 30, 15, 3,
            0, 0, 10, 30, 30, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 0,
    };

    static final int[] mgKnightPositionBonus = {
            -50, -40, -30, -30, -30, -30, -40, -50,
            -40, -20, 0, 5, 5, 0, -20, -40,
            -30, 5, 10, 15, 15, 10, 5, -30,
            -30, 0, 15, 20, 20, 15, 0, -30,
            -30, 5, 15, 20, 20, 15, 5, -30,
            -30, 0, 10, 15, 15, 10, 0, -30,
            -40, -20, 0, 0, 0, 0, -20, -40,
            -50, -40, -30, -30, -30, -30, -40, -50
    };

    static final int[] mgKingPositionBonus = {
            -65, -65, -65, -65, -65, -65, -65, -65,
            -55, -55, -55, -55, -55, -55, -55, -55,
            -45, -45, -45, -45, -45, -45, -45, -45,
            -35, -35, -35, -35, -35, -35, -35, -35,
            -25, -25, -25, -25, -25, -25, -25, -25,
            -15, -15, -15, -15, -15, -15, -15, -15,
            -5, -5, -5, -5, -5, -5, -5, -5,
            25, 15, 0, 0, 0, 0, 15, 25,
    };

    static final int[] egKingPositionBonus = {
            -50, -40, -30, -20, -20, -30, -40, -50,
            -30, -20, -10, 0, 0, -10, -20, -30,
            -30, -10, 20, 30, 30, 20, -10, -30,
            -30, -10, 30, 40, 40, 30, -10, -30,
            -30, -10, 30, 40, 40, 30, -10, -30,
            -30, -10, 20, 30, 30, 20, -10, -30,
            -30, -30, 0, 0, 0, 0, -30, -30,
            -50, -40, -30, -20, -20, -30, -40, -50,
    };

    private final Board board;

    public Evaluater(Board board) {
        this.board = board;
    }

    public int evaluate() {
        int mgScore = evaluateMiddlegame();
        int egScore = evaluateEndgame();

        int phase = calculatePhase();
        int score = (mgScore * (TOTAL_PHASE - phase) + egScore * phase) / TOTAL_PHASE;

        if (board.colorToMove == Colors.BLACK) score = -score;

        board.positionsEvaluated++;
        return score;
    }

    private int calculatePhase() {
        int phase = TOTAL_PHASE;

        phase -= board.pieceCounts[W_KNIGHT] + board.pieceCounts[B_KNIGHT];
        phase -= board.pieceCounts[W_BISHOP] + board.pieceCounts[B_BISHOP];
        phase -= 2 * (board.pieceCounts[W_ROOK] + board.pieceCounts[B_ROOK]);
        phase -= 4 * (board.pieceCounts[W_QUEEN] + board.pieceCounts[B_QUEEN]);

        if (phase < 0) return 0; // Clamp if promotions push above the opening total
        return Math.min(phase, TOTAL_PHASE);
    }

    private int materialForColor(int color) {
        int score = 0;

        score += board.pieceCounts[PAWN | color] * PAWN_VALUE;
        score += board.pieceCounts[KNIGHT | color] * KNIGHT_VALUE;
        score += board.pieceCounts[BISHOP | color] * BISHOP_VALUE;
        score += board.pieceCounts[ROOK | color] * ROOK_VALUE;
        score += board.pieceCounts[QUEEN | color] * QUEEN_VALUE;
        score += board.pieceCounts[KING | color] * KING_VALUE;

        return score;
    }

    private int evaluateMiddlegame() {
        int score = 0;

        score += materialForColor(Colors.WHITE);
        score -= materialForColor(Colors.BLACK);

        long wPawns = board.piecesBB[W_PAWN];
        while (wPawns != 0) {
            int square = Long.numberOfTrailingZeros(wPawns);
            score += mgPawnPositionBonus[square];
            wPawns &= wPawns - 1;
        }
        long wKnights = board.piecesBB[W_KNIGHT];
        while (wKnights != 0) {
            int square = Long.numberOfTrailingZeros(wKnights);
            score += mgKnightPositionBonus[square];
            wKnights &= wKnights - 1;
        }
        long wKings = board.piecesBB[W_KING];
        while (wKings != 0) {
            int square = Long.numberOfTrailingZeros(wKings);
            score += mgKingPositionBonus[square];
            wKings &= wKings - 1;
        }

        long bPawns = board.piecesBB[B_PAWN];
        while (bPawns != 0) {
            int square = Long.numberOfTrailingZeros(bPawns);
            score -= mgPawnPositionBonus[63 - square];
            bPawns &= bPawns - 1;
        }
        long bKnights = board.piecesBB[B_KNIGHT];
        while (bKnights != 0) {
            int square = Long.numberOfTrailingZeros(bKnights);
            score -= mgKnightPositionBonus[63 - square];
            bKnights &= bKnights - 1;
        }
        long bKings = board.piecesBB[B_KING];
        while (bKings != 0) {
            int square = Long.numberOfTrailingZeros(bKings);
            score -= mgKingPositionBonus[63 - square];
            bKings &= bKings - 1;
        }

        return score;
    }

    private int evaluateEndgame() {
        int score = 0;

        score += materialForColor(Colors.WHITE);
        score -= materialForColor(Colors.BLACK);

        long wPawns = board.piecesBB[W_PAWN];
        while (wPawns != 0) {
            int square = Long.numberOfTrailingZeros(wPawns);
            score += mgPawnPositionBonus[square];
            wPawns &= wPawns - 1;
        }
        long wKnights = board.piecesBB[W_KNIGHT];
        while (wKnights != 0) {
            int square = Long.numberOfTrailingZeros(wKnights);
            score += mgKnightPositionBonus[square];
            wKnights &= wKnights - 1;
        }
        long wKings = board.piecesBB[W_KING];
        while (wKings != 0) {
            int square = Long.numberOfTrailingZeros(wKings);
            score += egKingPositionBonus[square];
            wKings &= wKings - 1;
        }

        long bPawns = board.piecesBB[B_PAWN];
        while (bPawns != 0) {
            int square = Long.numberOfTrailingZeros(bPawns);
            score -= mgPawnPositionBonus[63 - square];
            bPawns &= bPawns - 1;
        }
        long bKnights = board.piecesBB[B_KNIGHT];
        while (bKnights != 0) {
            int square = Long.numberOfTrailingZeros(bKnights);
            score -= mgKnightPositionBonus[63 - square];
            bKnights &= bKnights - 1;
        }
        long bKings = board.piecesBB[B_KING];
        while (bKings != 0) {
            int square = Long.numberOfTrailingZeros(bKings);
            score -= egKingPositionBonus[63 - square];
            bKings &= bKings - 1;
        }

        return score;
    }

    public static int getPieceValue(int piece) {
        return switch (piece & 0b111) {
            case PAWN -> PAWN_VALUE;
            case KNIGHT -> KNIGHT_VALUE;
            case BISHOP -> BISHOP_VALUE;
            case ROOK -> ROOK_VALUE;
            case QUEEN -> QUEEN_VALUE;
            case KING -> KING_VALUE;
            default -> 0;
        };
    }
}
