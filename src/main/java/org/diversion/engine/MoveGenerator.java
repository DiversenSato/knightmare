package org.diversion.engine;

import org.diversion.engine.movement.Move;
import org.diversion.engine.movement.MoveFlags;

import java.util.Arrays;

import static org.diversion.engine.Bitboards.*;
import static org.diversion.engine.Piece.*;

public class MoveGenerator {
    private static final int[] pawnCaptureOffsets = {-1, 1};
    private static final long[] knightMovesBB = new long[64];
    private static final int[][] bishopDirections = {
            {-1, -1},
            {-1, 1},
            {1, -1},
            {1, 1},
    };
    private static final int[][] rookDirections = {
            {-1, 0},
            {1, 0},
            {0, -1},
            {0, 1},
    };
    private static final int[][] queenDirections = {
            {-1, -1},
            {-1, 1},
            {1, -1},
            {1, 1},
            {-1, 0},
            {1, 0},
            {0, -1},
            {0, 1},
    };
    private static final long[] kingMovesBB = new long[64];

    static {
        int[][] knightMoves = {
                {-2, -1},
                {-2, 1},
                {-1, -2},
                {-1, 2},
                {1, -2},
                {1, 2},
                {2, -1},
                {2, 1},
        };

        for (int rank = 0; rank < 8; rank++) {
            for (int file = 0; file < 8; file++) {
                int square = file + rank * 8;
                long moves = 0;

                for (int[] knightMovePairs : knightMoves) {
                    int toRank = rank + knightMovePairs[0];
                    int toFile = file + knightMovePairs[1];

                    if (toRank < 0 || toRank > 7) continue;
                    if (toFile < 0 || toFile > 7) continue;

                    moves ^= 1L << (toFile + toRank * 8);
                }

                knightMovesBB[square] = moves;
            }
        }
    }

    static {
        int[][] kingMoves = {
                {-1, -1},
                {-1, 0},
                {-1, 1},
                {0, -1},
                {0, 1},
                {1, -1},
                {1, 0},
                {1, 1},
        };

        for (int rank = 0; rank < 8; rank++) {
            for (int file = 0; file < 8; file++) {
                int square = file + rank * 8;
                long moves = 0;

                for (int[] kingMovePairs : kingMoves) {
                    int toRank = rank + kingMovePairs[0];
                    int toFile = file + kingMovePairs[1];

                    if (toRank < 0 || toRank > 7) continue;
                    if (toFile < 0 || toFile > 7) continue;

                    moves ^= 1L << (toFile + toRank * 8);
                }

                kingMovesBB[square] = moves;
            }
        }
    }

    Board board;

    public MoveGenerator(Board board) {
        this.board = board;
    }

    public short[] generateMoves(long targetMask, boolean includeQuiet) {
        short[] moves = new short[128];
        int moveIndex = generatePawnMoves(moves, targetMask, includeQuiet);

        long knights = board.piecesBB[KNIGHT | board.colorToMove];
        while (knights != 0) {
            int fromIndex = Long.numberOfTrailingZeros(knights);
            knights &= knights - 1; // Pop first bit

            long attacks = knightMovesBB[fromIndex] & targetMask;
            while (attacks != 0) {
                int targetSquare = Long.numberOfTrailingZeros(attacks);
                attacks ^= 1L << targetSquare;

                int targetPiece = board.pieces[targetSquare];
                if (targetPiece == EMPTY_PIECE) {
                    if (includeQuiet) moves[moveIndex++] = Move.create(fromIndex, targetSquare);
                } else if (Piece.getColor(targetPiece) != board.colorToMove) {
                    moves[moveIndex++] = Move.create(fromIndex, targetSquare, MoveFlags.CAPTURE);
                }
            }
        }

        long us = board.piecesBB[board.colorToMove | PAWN] | board.piecesBB[board.colorToMove | KNIGHT] | board.piecesBB[board.colorToMove | BISHOP] | board.piecesBB[board.colorToMove | ROOK] | board.piecesBB[board.colorToMove | QUEEN] | board.piecesBB[board.colorToMove | KING]; // board.piecesByColorBB[board.colorToMove >> 4];
        while (us != 0) {
            int fromIndex = Long.numberOfTrailingZeros(us);
            us &= us - 1; // Pop first bit

            int piece = board.pieces[fromIndex];
            int currentPieceColor = Piece.getColor(piece);

            int pieceType = Piece.type(piece);
            if (pieceType == PAWN) {
                int direction = currentPieceColor == Colors.WHITE ? 8 : -8;
                int forwardIndex = fromIndex + direction;
                int currentRank = fromIndex / 8;
                int enPassantRank = currentPieceColor == Colors.WHITE ? 4 : 3;

                // Check en passant captures
                if (board.enPassantTarget != 0 && currentRank == enPassantRank && (targetMask & (1L << board.enPassantTarget)) != 0) {
                    if (Math.abs(board.enPassantTarget - forwardIndex) == 1) {
                        moves[moveIndex++] = Move.create(fromIndex, board.enPassantTarget, MoveFlags.EN_PASSANT_CAPTURE);
                    }
                }

                final int currentFile = fromIndex % 8;
                for (int offset : pawnCaptureOffsets) {
                    if (currentFile == 0 && offset == -1) continue;
                    if (currentFile == 7 && offset == 1) continue;

                    int captureIndex = forwardIndex + offset;
                    if ((targetMask & (1L << captureIndex)) == 0) continue;

                    int targetPiece = board.pieces[captureIndex];
                    if (targetPiece != EMPTY_PIECE && Piece.getColor(targetPiece) != currentPieceColor) {
                        if (captureIndex >= 56 || captureIndex < 8) {
                            // Capture promotions
                            moves[moveIndex++] = Move.create(fromIndex, captureIndex, MoveFlags.QUEEN_PROMOTION_CAPTURE);
                            moves[moveIndex++] = Move.create(fromIndex, captureIndex, MoveFlags.ROOK_PROMOTION_CAPTURE);
                            moves[moveIndex++] = Move.create(fromIndex, captureIndex, MoveFlags.BISHOP_PROMOTION_CAPTURE);
                            moves[moveIndex++] = Move.create(fromIndex, captureIndex, MoveFlags.KNIGHT_PROMOTION_CAPTURE);
                        } else {
                            // Captures
                            moves[moveIndex++] = Move.create(fromIndex, captureIndex, MoveFlags.CAPTURE);
                        }
                    }
                }
            } else if (pieceType == BISHOP) {
                for (int[] moveDirections : bishopDirections) {
                    int dr = moveDirections[0];
                    int df = moveDirections[1];

                    int newRank = fromIndex / 8 + dr;
                    int newFile = (fromIndex % 8) + df;
                    while (newRank >= 0 && newRank <= 7 && newFile >= 0 && newFile <= 7) {
                        int targetIndex = newRank * 8 + newFile;
                        int targetPiece = board.pieces[targetIndex];

                        if (targetPiece == EMPTY_PIECE) {
                            if (includeQuiet && (targetMask & (1L << targetIndex)) != 0) moves[moveIndex++] = Move.create(fromIndex, targetIndex);
                        } else {
                            if (Piece.getColor(targetPiece) != currentPieceColor && (targetMask & (1L << targetIndex)) != 0) {
                                moves[moveIndex++] = Move.create(fromIndex, targetIndex, MoveFlags.CAPTURE);
                            }
                            break;
                        }
                        newRank += dr;
                        newFile += df;
                    }
                }
            } else if (pieceType == ROOK) {
                for (int[] moveDirections : rookDirections) {
                    int dr = moveDirections[0];
                    int df = moveDirections[1];

                    int newRank = fromIndex / 8 + dr;
                    int newFile = (fromIndex % 8) + df;
                    while (newRank >= 0 && newRank <= 7 && newFile >= 0 && newFile <= 7) {
                        int targetIndex = newRank * 8 + newFile;
                        int targetPiece = board.pieces[targetIndex];

                        if (targetPiece == EMPTY_PIECE) {
                            if (includeQuiet) moves[moveIndex++] = Move.create(fromIndex, targetIndex);
                        } else {
                            if (Piece.getColor(targetPiece) != currentPieceColor) {
                                moves[moveIndex++] = Move.create(fromIndex, targetIndex, MoveFlags.CAPTURE);
                            }
                            break;
                        }
                        newRank += dr;
                        newFile += df;
                    }
                }
            } else if (pieceType == QUEEN) {
                for (int[] moveDirections : queenDirections) {
                    int dr = moveDirections[0];
                    int df = moveDirections[1];

                    int newRank = fromIndex / 8 + dr;
                    int newFile = (fromIndex % 8) + df;
                    while (newRank >= 0 && newRank <= 7 && newFile >= 0 && newFile <= 7) {
                        int targetIndex = newRank * 8 + newFile;
                        int targetPiece = board.pieces[targetIndex];

                        if (targetPiece == EMPTY_PIECE) {
                            if (includeQuiet) moves[moveIndex++] = Move.create(fromIndex, targetIndex);
                        } else {
                            if (Piece.getColor(targetPiece) != currentPieceColor) {
                                moves[moveIndex++] = Move.create(fromIndex, targetIndex, MoveFlags.CAPTURE);
                            }
                            break;
                        }
                        newRank += dr;
                        newFile += df;
                    }
                }
            } else if (pieceType == KING) {
                // King moves
                long attacks = kingMovesBB[fromIndex];
                while (attacks != 0) {
                    int toSquare = Long.numberOfTrailingZeros(attacks);
                    attacks ^= 1L << toSquare;

                    int targetPiece = board.pieces[toSquare];
                    if (targetPiece == EMPTY_PIECE) {
                        if (includeQuiet) moves[moveIndex++] = Move.create(fromIndex, toSquare);
                    } else if (Piece.getColor(targetPiece) != currentPieceColor) {
                        moves[moveIndex++] = Move.create(fromIndex, toSquare, MoveFlags.CAPTURE);
                    }
                }

                if (!includeQuiet) continue;

                // Castling
                if (board.colorToMove == Colors.WHITE) {
                    if ((board.castlingRights & 0b1000) != 0 && board.pieces[fromIndex + 1] == 0 && board.pieces[fromIndex + 2] == 0) {
                        // White king-side
                        moves[moveIndex++] = Move.create(fromIndex, fromIndex + 2, MoveFlags.KING_CASTLE);
                    }
                    if ((board.castlingRights & 0b0100) != 0 && board.pieces[fromIndex - 1] == 0 && board.pieces[fromIndex - 2] == 0 && board.pieces[fromIndex - 3] == 0) {
                        // White queen-side
                        moves[moveIndex++] = Move.create(fromIndex, fromIndex - 2, MoveFlags.QUEEN_CASTLE);
                    }
                } else {
                    if ((board.castlingRights & 0b0010) != 0 && board.pieces[fromIndex + 1] == 0 && board.pieces[fromIndex + 2] == 0) {
                        // Black king-side
                        moves[moveIndex++] = Move.create(fromIndex, fromIndex + 2, MoveFlags.KING_CASTLE);
                    }
                    if ((board.castlingRights & 0b0001) != 0 && board.pieces[fromIndex - 1] == 0 && board.pieces[fromIndex - 2] == 0 && board.pieces[fromIndex - 3] == 0) {
                        // White queen-side
                        moves[moveIndex++] = Move.create(fromIndex, fromIndex - 2, MoveFlags.QUEEN_CASTLE);
                    }
                }
            }
        }

        return Arrays.copyOfRange(moves, 0, moveIndex);
    }

    private int generatePawnMoves(short[] moves, long targetMask, boolean includeQuiet) {
        if (!includeQuiet) return 0;
        int moveIndex = 0;
        long allPieces = board.piecesBB[W_PAWN] | board.piecesBB[B_PAWN] |
                board.piecesBB[W_KNIGHT] | board.piecesBB[B_KNIGHT] |
                board.piecesBB[W_BISHOP] | board.piecesBB[B_BISHOP] |
                board.piecesBB[W_ROOK] | board.piecesBB[B_ROOK] |
                board.piecesBB[W_QUEEN] | board.piecesBB[B_QUEEN] |
                board.piecesBB[W_KING] | board.piecesBB[B_KING];
        long emptySquares = ~allPieces;

        // Generate single pushes
        int upDirection = board.colorToMove == Colors.WHITE ? 8 : -8;
        long startingRank = board.colorToMove == Colors.WHITE ? RANK_3 : Bitboards.RANK_6;
        long promotionRank = board.colorToMove == Colors.WHITE ? Bitboards.RANK_8 : Bitboards.RANK_1;
        long pawns = board.piecesBB[PAWN | board.colorToMove];
        long singlePushSquares = Bitboards.leftShift(pawns, upDirection) & emptySquares & ~promotionRank & targetMask;
        long promotionSquares = Bitboards.leftShift(pawns, upDirection) & emptySquares & promotionRank & targetMask;
        long doublePushSquares = Bitboards.leftShift(singlePushSquares & startingRank, upDirection) & emptySquares & targetMask;

        while (singlePushSquares != 0) {
            int targetSquare = Long.numberOfTrailingZeros(singlePushSquares);
            singlePushSquares &= singlePushSquares - 1;

            moves[moveIndex++] = Move.create(targetSquare - upDirection, targetSquare);
        }
        while (promotionSquares != 0) {
            int targetSquare = Long.numberOfTrailingZeros(promotionSquares);
            promotionSquares &= promotionSquares - 1;

            moves[moveIndex++] = Move.create(targetSquare - upDirection, targetSquare, MoveFlags.QUEEN_PROMOTION);
            moves[moveIndex++] = Move.create(targetSquare - upDirection, targetSquare, MoveFlags.ROOK_PROMOTION);
            moves[moveIndex++] = Move.create(targetSquare - upDirection, targetSquare, MoveFlags.BISHOP_PROMOTION);
            moves[moveIndex++] = Move.create(targetSquare - upDirection, targetSquare, MoveFlags.KNIGHT_PROMOTION);
        }
        while (doublePushSquares != 0) {
            int targetSquare = Long.numberOfTrailingZeros(doublePushSquares);
            doublePushSquares &= doublePushSquares - 1;

            moves[moveIndex++] = Move.create(targetSquare - upDirection * 2, targetSquare, MoveFlags.DOUBLE_PAWN_PUSH);
        }

        return moveIndex;
    }

    public short[] generateLegalMoves() {
        return generateLegalMoves(true);
    }

    public short[] generateLegalMoves(boolean includeQuiet) {
        short[] allMoves = generateMoves(-1, includeQuiet);
        short[] legalMoves = new short[allMoves.length];
        int legalMovesIndex = 0;
        int opponentColor = board.colorToMove == Colors.WHITE ? Colors.BLACK : Colors.WHITE;
        int kingSquare = Long.numberOfTrailingZeros(board.piecesBB[KING | board.colorToMove]);

        for (short move : allMoves) {
            boolean isCastling = Move.isCastling(move);
            
            if (isCastling) {
                // Can't castle if king is in check
                if (isSquareAttacked(kingSquare, opponentColor)) continue;
                
                // Check if the square that the king passes through is attacked
                int fromSquare = Move.fromIndex(move);
                int toSquare = Move.toIndex(move);
                int middleSquare = fromSquare + (toSquare - fromSquare) / 2;
                if (isSquareAttacked(middleSquare, opponentColor)) continue;
                
                // Check if destination square is attacked
                if (isSquareAttacked(toSquare, opponentColor)) continue;
            }

            // Make the move and check if our king is in check
            var previousState = board.makeMove(move);
            int toSquare = Move.toIndex(move);
            int newKingSquare = (board.pieces[toSquare] & 7) == KING ? toSquare : kingSquare;
            boolean kingInCheck = isSquareAttacked(newKingSquare, opponentColor);
            board.undoMove(move, previousState);

            if (!kingInCheck) {
                legalMoves[legalMovesIndex++] = move;
            }
        }

        return Arrays.copyOfRange(legalMoves, 0, legalMovesIndex);
    }

    short[] generateMovesForSquare(int square) {
        return generateMoves(1L << square, false);
    }

    private long pawnAttacks(int color) {
        long pawns = board.piecesBB[PAWN | color];
        long attacks = 0L;

        int pawnDirection = color == Colors.WHITE ? 8 : -8;

        attacks |= Bitboards.leftShift(pawns & ~FILE_A, pawnDirection - 1); // Capture to the left
        attacks |= Bitboards.leftShift(pawns & ~FILE_H, pawnDirection + 1); // Capture to the right

        return attacks;
    }

    public boolean isSquareAttacked(int square, int attackingColor) {
        int squareRank = square / 8;
        int squareFile = square % 8;

        // Check for pawn attacks
        if ((pawnAttacks(attackingColor) & (1L << square)) != 0) return true;

        // Check for knight attacks
        long knights = board.piecesBB[KNIGHT | attackingColor];
        while (knights != 0) {
            int knightSquare = Long.numberOfTrailingZeros(knights);
            knights &= knights - 1; // Pop first bit

            if ((knightMovesBB[knightSquare] & (1L << square)) != 0) {
                return true;
            }
        }

        // This is somehow not the same as above?
        //long knightAttacks = knightMovesBB[square];
        //if ((knightAttacks & knights) != 0) return true;

        // Check for king attacks
        long kings = board.piecesBB[KING | attackingColor];
        while (kings != 0) {
            int kingSquare = Long.numberOfTrailingZeros(kings);
            kings &= kings - 1; // Pop first bit

            if ((kingMovesBB[kingSquare] & (1L << square)) != 0) {
                return true;
            }
        }
        //long kingAttacks = kingMovesBB[square];
        //if ((kingAttacks & board.piecesBB[KING | attackingColor]) != 0) return true;

        // Check for sliding piece attacks (bishop, rook, queen)
        long allPieces = board.piecesBB[W_PAWN] | board.piecesBB[B_PAWN] |
                board.piecesBB[W_KNIGHT] | board.piecesBB[B_KNIGHT] |
                board.piecesBB[W_BISHOP] | board.piecesBB[B_BISHOP] |
                board.piecesBB[W_ROOK] | board.piecesBB[B_ROOK] |
                board.piecesBB[W_QUEEN] | board.piecesBB[B_QUEEN] |
                board.piecesBB[W_KING] | board.piecesBB[B_KING];

        // Bishop and Queen diagonal attacks
        for (int[] direction : bishopDirections) {
            int dr = direction[0];
            int df = direction[1];
            int newRank = squareRank + dr;
            int newFile = squareFile + df;
            while (newRank >= 0 && newRank <= 7 && newFile >= 0 && newFile <= 7) {
                int targetSquare = newRank * 8 + newFile;
                if ((allPieces & (1L << targetSquare)) != 0) {
                    int piece = board.pieces[targetSquare];
                    if (Piece.getColor(piece) == attackingColor) {
                        int type = Piece.type(piece);
                        if (type == BISHOP || type == QUEEN) return true;
                    }
                    break;
                }
                newRank += dr;
                newFile += df;
            }
        }

        // Rook and Queen straight attacks
        for (int[] direction : rookDirections) {
            int dr = direction[0];
            int df = direction[1];
            int newRank = squareRank + dr;
            int newFile = squareFile + df;
            while (newRank >= 0 && newRank <= 7 && newFile >= 0 && newFile <= 7) {
                int targetSquare = newRank * 8 + newFile;
                if ((allPieces & (1L << targetSquare)) != 0) {
                    int piece = board.pieces[targetSquare];
                    if (Piece.getColor(piece) == attackingColor) {
                        int type = Piece.type(piece);
                        if (type == ROOK || type == QUEEN) return true;
                    }
                    break;
                }
                newRank += dr;
                newFile += df;
            }
        }

        return false;
    }

    public int performanceTest(int depth) {
        return performanceTest(depth, 0);
    }

    public int performanceTest(int depth, int depthFromRoot) {
        if (depth == 0) return 1;

        short[] moves = board.moveGenerator.generateLegalMoves(true);
        int numPositions = 0;

        if (depth == 1) return moves.length;

        for (short move : moves) {
            var state = board.makeMove(move);
            numPositions += performanceTest(depth - 1, depthFromRoot + 1);
            board.undoMove(move, state);
        }

        return numPositions;
    }

    public int divide(int depth, int depthFromRoot) {
        if (depth == 0) return 1;

        short[] moves = board.moveGenerator.generateLegalMoves(true);
        int numPositions = 0;

        if (depth == 1) {
            if (depthFromRoot == 0) {
                for (short move : moves) {
                    System.out.println(Move.toString(move) + ": 1");
                }
            }
            return moves.length;
        }

        for (short move : moves) {
            var state = board.makeMove(move);
            int nodesSearched = performanceTest(depth - 1, depthFromRoot + 1);
            board.undoMove(move, state);

            numPositions += nodesSearched;

            if (depthFromRoot == 0) {
                System.out.println(Move.toString(move) + ": " + nodesSearched);
            }
        }

        return numPositions;
    }
}
