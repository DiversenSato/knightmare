package org.diversion.engine.movement;

public class MoveFlags {
    public static final byte QUIET = 0;
    public static final byte DOUBLE_PAWN_PUSH = 1;
    public static final byte KING_CASTLE = 2;
    public static final byte QUEEN_CASTLE = 3;
    public static final byte CAPTURE = 4;
    public static final byte EN_PASSANT_CAPTURE = 5;
    public static final byte KNIGHT_PROMOTION = 8;
    public static final byte BISHOP_PROMOTION = 9;
    public static final byte ROOK_PROMOTION = 10;
    public static final byte QUEEN_PROMOTION = 11;
    public static final byte KNIGHT_PROMOTION_CAPTURE = 12;
    public static final byte BISHOP_PROMOTION_CAPTURE = 13;
    public static final byte ROOK_PROMOTION_CAPTURE = 14;
    public static final byte QUEEN_PROMOTION_CAPTURE = 15;
}
