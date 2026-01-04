package org.diversion.engine;

import org.diversion.Logger;
import org.jetbrains.annotations.NotNull;

import java.util.*;

import static org.diversion.engine.Piece.*;

public class Board {

    int colorToMove = Colors.WHITE;
    int[] pieces = new int[64];
    long[] piecesBB = new long[23];
    int[] pieceCounts = new int[23];
    public long[] piecesByColorBB = new long[2];

    int castlingRights = 0b1111;
    int enPassantTarget;
    int halfMoveClock = 0;
    int fullMoveNumber = 1;
    public int positionsEvaluated = 0;

    public static final long[] zobristCodes = new long[781];
    public static final int colorToMoveHashCodeIndex = 768;
    private long hash = 0;

    // Zobrist initialization
    static {
        Random rand = new Random();
        for (int i = 0; i < 64; i++) {
            for (int j = 0; j < 12; j++) {
                zobristCodes[j + i * 12] = rand.nextLong();
            }
        }
        zobristCodes[colorToMoveHashCodeIndex] = rand.nextLong();  // Side to move code
        zobristCodes[769] = rand.nextLong();  // White king-side castle
        zobristCodes[770] = rand.nextLong();  // White king-side castle
        zobristCodes[771] = rand.nextLong();  // Black king-side castle
        zobristCodes[772] = rand.nextLong();  // Black king-side castle
        for (int i = 0; i < 8; i++) {
            zobristCodes[773 + i] = rand.nextLong();  // En-passant files
        }
    }

    public final MoveGenerator moveGenerator = new MoveGenerator(this);
    public final Evaluater evaluater = new Evaluater(this);
    private final Logger logger = new Logger(Board.class.getSimpleName());

    public Board() {
        loadFEN("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1");
    }

    public Board(String fen) {
        loadFEN(fen);
    }

    public BoardState makeMove(int move) {
        BoardState previousState = new BoardState(castlingRights, enPassantTarget, halfMoveClock);
        final int fromIndex = Move.fromIndex(move);
        if (pieces[fromIndex] == EMPTY_PIECE) {
            System.out.println("Error dump:");
            System.out.println(this);
            System.out.println("white knights bb:");
            Bitboards.printBitboard(piecesBB[W_KNIGHT]);
            System.out.println("black knights bb:");
            Bitboards.printBitboard(piecesBB[B_KNIGHT]);
            System.out.println("fen: " + getFen());
            System.out.println("move: " + move);
            System.out.println("move: " + Move.toString(move));
            throw new IllegalArgumentException("There is no piece to move at square " + fromIndex);
        }
        final int toIndex = Move.toIndex(move);
        final int movedType = Move.movedType(move);
        final int capturedType = Move.capturedType(move);
        final int promotionType = Move.promotionType(move);
        final int opponentColor = colorToMove == Colors.WHITE ? Colors.BLACK : Colors.WHITE;

        int movedPiece = movedType | colorToMove;

        int zobristColor = colorToMove == Colors.WHITE ? 0 : 6;
        if (Move.isEnPassant(move)) {
            int direction = colorToMove == Colors.WHITE ? -8 : 8;
            int captureSquare = toIndex + direction;
            pieces[fromIndex] = EMPTY_PIECE;
            pieces[toIndex] = movedType | colorToMove;
            pieces[captureSquare] = EMPTY_PIECE;

            piecesBB[movedType | colorToMove] ^= 1L << fromIndex;
            piecesBB[movedType | colorToMove] ^= 1L << toIndex;
            piecesBB[movedType | opponentColor] ^= 1L << captureSquare;

            piecesByColorBB[colorToMove >> 4] ^= 1L << fromIndex;
            piecesByColorBB[colorToMove >> 4] ^= 1L << toIndex;
            piecesByColorBB[opponentColor >> 4] ^= 1L << captureSquare;

            pieceCounts[PAWN | opponentColor]--;

            hash ^= zobristCodes[movedType - 1 + zobristColor + fromIndex * 12]; // Removes moved piece
            hash ^= zobristCodes[movedType - 1 + zobristColor + toIndex * 12]; // Adds moved piece
            hash ^= zobristCodes[6 - zobristColor + captureSquare * 12]; // Removes captured pawn
        } else if (promotionType != EMPTY_PIECE) {
            pieces[fromIndex] = EMPTY_PIECE;
            pieces[toIndex] = promotionType | colorToMove;

            piecesBB[movedType | colorToMove] ^= 1L << fromIndex;
            piecesBB[promotionType | colorToMove] ^= 1L << toIndex;

            piecesByColorBB[colorToMove >> 4] ^= 1L << fromIndex;
            piecesByColorBB[colorToMove >> 4] ^= 1L << toIndex;

            if (capturedType != 0) {
                piecesBB[capturedType | opponentColor] ^= 1L << toIndex;
                piecesByColorBB[opponentColor >> 4] ^= 1L << toIndex;
                pieceCounts[capturedType | opponentColor]--;
                hash ^= zobristCodes[capturedType + 5 - zobristColor + toIndex * 12]; // Removes captured piece
            }

            pieceCounts[movedType | colorToMove]--;
            pieceCounts[promotionType | colorToMove]++;

            hash ^= zobristCodes[movedType - 1 + zobristColor + fromIndex * 12]; // Removes moved piece
            hash ^= zobristCodes[promotionType - 1 + zobristColor + toIndex * 12]; // Adds promoted piece
        } else if (Move.isCastling(move)) {
            pieces[fromIndex] = EMPTY_PIECE;
            piecesBB[movedPiece] ^= 1L << fromIndex;
            piecesByColorBB[colorToMove >> 4] ^= 1L << fromIndex;
            hash ^= zobristCodes[movedType - 1 + zobristColor + fromIndex * 12]; // Removes moved piece

            pieces[toIndex] = movedPiece;
            piecesBB[movedPiece] ^= 1L << toIndex;
            piecesByColorBB[colorToMove >> 4] ^= 1L << toIndex;
            hash ^= zobristCodes[movedType - 1 + zobristColor + toIndex * 12];

            int rookFromSquare = toIndex > fromIndex ? toIndex + 1 : toIndex - 2;
            pieces[rookFromSquare] = EMPTY_PIECE; // Remove rook
            piecesBB[ROOK | colorToMove] ^= 1L << rookFromSquare;
            piecesByColorBB[colorToMove >> 4] ^= 1L << rookFromSquare;
            hash ^= zobristCodes[ROOK - 1 + zobristColor + rookFromSquare * 12];

            int rookToSquare = toIndex > fromIndex ? toIndex - 1 : toIndex + 1;
            pieces[rookToSquare] = ROOK | colorToMove; // Add rook
            piecesBB[ROOK | colorToMove] ^= 1L << rookToSquare;
            piecesByColorBB[colorToMove >> 4] ^= 1L << rookToSquare;
            hash ^= zobristCodes[ROOK - 1 + zobristColor + rookToSquare * 12];
        } else {
            pieces[fromIndex] = EMPTY_PIECE;
            pieces[toIndex] = movedType | colorToMove;

            piecesBB[movedType | colorToMove] ^= 1L << fromIndex;
            piecesBB[movedType | colorToMove] ^= 1L << toIndex;

            piecesByColorBB[colorToMove >> 4] ^= 1L << fromIndex;
            piecesByColorBB[colorToMove >> 4] ^= 1L << toIndex;

            if (capturedType != 0) {
                piecesBB[capturedType | opponentColor] ^= 1L << toIndex;
                piecesByColorBB[opponentColor >> 4] ^= 1L << toIndex;
                pieceCounts[capturedType | opponentColor]--;
                hash ^= zobristCodes[capturedType + 5 - zobristColor + toIndex * 12]; // Removes captured piece
            }

            hash ^= zobristCodes[movedType - 1 + zobristColor + fromIndex * 12]; // Removes moved piece
            hash ^= zobristCodes[movedType - 1 + zobristColor + toIndex * 12]; // Adds moved piece
        }

        this.halfMoveClock++;
        if (Move.isCapture(move) || movedType == PAWN) {
            this.halfMoveClock = 0;
        }

        // Check en passant target
        if (movedType == PAWN && Math.abs(toIndex - fromIndex) == 16) {
            enPassantTarget = (fromIndex + toIndex) / 2;
        } else {
            enPassantTarget = 0;
        }

        if (movedType == KING) {
            castlingRights &= colorToMove == Colors.WHITE ? 0b0011 : 0b1100;
        } else if (movedType == ROOK) {
            if (fromIndex == 0) this.castlingRights &= 0b1011;
            else if (fromIndex == 7) this.castlingRights &= 0b0111;
            else if (fromIndex == 56) this.castlingRights &= 0b1110;
            else if (fromIndex == 63) this.castlingRights &= 0b1101;
        }
        if (capturedType == ROOK) {
            if (toIndex == 0) this.castlingRights &= 0b1011;
            else if (toIndex == 7) this.castlingRights &= 0b0111;
            else if (toIndex == 56) this.castlingRights &= 0b1110;
            else if (toIndex == 63) this.castlingRights &= 0b1101;
        }

        switchColorToMove();
        if (colorToMove == Colors.WHITE) fullMoveNumber++;

        return previousState;
    }

    public boolean isInCheck() {
        int kingSquare = Long.numberOfTrailingZeros(piecesBB[KING | colorToMove]);
        int opponentColor = colorToMove == Colors.WHITE ? Colors.BLACK : Colors.WHITE;
        return moveGenerator.isSquareAttacked(kingSquare, opponentColor);
    }

    public void undoMove(int move, @NotNull BoardState previousState) {
        final int opponentColor = colorToMove;
        final int fromSquare = Move.fromIndex(move);
        final int toSquare = Move.toIndex(move);
        final int movedType = Move.movedType(move);
        final int capturedType = Move.capturedType(move);
        final int promotionType = Move.promotionType(move);

        switchColorToMove();
        castlingRights = previousState.castlingRights();
        enPassantTarget = previousState.enPassantTarget();
        halfMoveClock = previousState.halfmoveClock();
        if (colorToMove == Colors.BLACK) fullMoveNumber--;

        final int movedPiece = movedType | colorToMove;

        int zobristColor = colorToMove == Colors.WHITE ? 0 : 6;
        if (Move.isEnPassant(move)) {
            int direction = colorToMove == Colors.WHITE ? -8 : 8;
            int captureSquare = toSquare + direction;
            pieces[fromSquare] = movedPiece;
            pieces[toSquare] = EMPTY_PIECE;
            pieces[captureSquare] = PAWN | opponentColor;

            piecesBB[movedPiece] ^= 1L << fromSquare;
            piecesBB[movedPiece] ^= 1L << toSquare;
            piecesBB[PAWN | opponentColor] ^= 1L << captureSquare;

            piecesByColorBB[colorToMove >> 4] ^= 1L << fromSquare;
            piecesByColorBB[colorToMove >> 4] ^= 1L << toSquare;
            piecesByColorBB[opponentColor >> 4] ^= 1L << captureSquare;

            pieceCounts[PAWN | opponentColor]++;

            hash ^= zobristCodes[movedType - 1 + zobristColor + fromSquare * 12]; // Removes moved piece
            hash ^= zobristCodes[movedType - 1 + zobristColor + toSquare * 12]; // Removes moved piece
            hash ^= zobristCodes[6 - zobristColor + captureSquare * 12]; // Adds captured pawn
        } else if (promotionType != 0) {
            pieces[fromSquare] = movedPiece;
            pieces[toSquare] = capturedType != 0 ? capturedType | opponentColor : EMPTY_PIECE; // Place captured piece or set empty if not a capture

            piecesBB[movedPiece] ^= 1L << fromSquare;
            piecesBB[promotionType | colorToMove] ^= 1L << toSquare;
            if (capturedType != 0) piecesBB[capturedType | opponentColor] ^= 1L << toSquare;

            piecesByColorBB[colorToMove >> 4] ^= 1L << fromSquare;
            piecesByColorBB[colorToMove >> 4] ^= 1L << toSquare;
            if (capturedType != 0) piecesByColorBB[opponentColor >> 4] ^= 1L << toSquare;

            pieceCounts[movedPiece]++;
            pieceCounts[promotionType | colorToMove]--;
            if (capturedType != 0) pieceCounts[capturedType | opponentColor]++;

            hash ^= zobristCodes[movedType - 1 + zobristColor + fromSquare * 12]; // Adds moved piece
            hash ^= zobristCodes[promotionType - 1 + zobristColor + toSquare * 12]; // Removes promoted piece
            if (capturedType != 0) hash ^= zobristCodes[capturedType - 1 + 6 - zobristColor + toSquare * 12]; // Adds captured piece
        } else if (Move.isCastling(move)) {
            pieces[fromSquare] = movedPiece;
            piecesBB[movedPiece] ^= 1L << fromSquare;
            piecesByColorBB[colorToMove >> 4] ^= 1L << fromSquare;
            hash ^= zobristCodes[movedType - 1 + zobristColor + fromSquare * 12]; // Adds moved piece

            pieces[toSquare] = EMPTY_PIECE;
            piecesBB[movedPiece] ^= 1L << toSquare;
            piecesByColorBB[colorToMove >> 4] ^= 1L << toSquare;
            hash ^= zobristCodes[movedType - 1 + zobristColor + toSquare * 12];

            int rookFromSquare = toSquare > fromSquare ? toSquare + 1 : toSquare - 2;
            pieces[rookFromSquare] = ROOK | colorToMove; // Add rook
            piecesBB[ROOK | colorToMove] ^= 1L << rookFromSquare;
            piecesByColorBB[colorToMove >> 4] ^= 1L << rookFromSquare;
            hash ^= zobristCodes[ROOK - 1 + zobristColor + rookFromSquare * 12];

            int rookToSquare = toSquare > fromSquare ? toSquare - 1 : toSquare + 1;
            pieces[rookToSquare] = EMPTY_PIECE; // Remove rook
            piecesBB[ROOK | colorToMove] ^= 1L << rookToSquare;
            piecesByColorBB[colorToMove >> 4] ^= 1L << rookToSquare;
            hash ^= zobristCodes[ROOK - 1 + zobristColor + rookToSquare * 12];
        } else {
            pieces[fromSquare] = movedPiece;
            pieces[toSquare] = capturedType != 0 ? capturedType | opponentColor : EMPTY_PIECE; // Place captured piece or set empty if not a capture

            piecesBB[movedPiece] ^= 1L << fromSquare;
            piecesBB[movedPiece] ^= 1L << toSquare;
            if (capturedType != 0) piecesBB[capturedType | opponentColor] ^= 1L << toSquare;

            piecesByColorBB[colorToMove >> 4] ^= 1L << fromSquare;
            piecesByColorBB[colorToMove >> 4] ^= 1L << toSquare;
            if (capturedType != 0) piecesByColorBB[opponentColor >> 4] ^= 1L << toSquare;

            if (capturedType != 0) pieceCounts[capturedType | opponentColor]++;

            hash ^= zobristCodes[movedType - 1 + zobristColor + fromSquare * 12]; // Adds moved piece
            hash ^= zobristCodes[movedType - 1 + zobristColor + toSquare * 12]; // Removes moved piece
            if (capturedType != 0) hash ^= zobristCodes[capturedType - 1 + 6 - zobristColor + toSquare * 12]; // Adds captured piece
        }
    }

    protected void switchColorToMove() {
        colorToMove = colorToMove == Colors.WHITE ? Colors.BLACK : Colors.WHITE;
        hash ^= zobristCodes[colorToMoveHashCodeIndex];
    }

    public void loadFEN(String fen) {
        String[] parts = fen.split(" ");
        if (parts.length != 6) {
            throw new IllegalArgumentException("FEN string too short");
        }

        // Reset state relating to pieces
        Arrays.fill(pieces, 0);
        Arrays.fill(piecesBB, 0);
        Arrays.fill(pieceCounts, 0);
        piecesByColorBB[0] = 0;
        piecesByColorBB[1] = 0;
        positionsEvaluated = 0;

        String[] piecePlacements = parts[0].split("/");
        for (int rank = 0; rank < 8; rank++) {
            int file = 0;
            for (int i = 0; i < piecePlacements[rank].length(); i++) {
                char c = piecePlacements[rank].charAt(i);
                if (c >= '1' && c <= '8') {
                    file += c - '0';
                } else {
                    int index = (7 - rank) * 8 + file;
                    int pieceColor = c == Character.toUpperCase(c) ? Colors.WHITE : Colors.BLACK;
                    pieces[index] =
                            switch (Character.toLowerCase(c)) {
                                case 'p' -> PAWN;
                                case 'n' -> KNIGHT;
                                case 'b' -> BISHOP;
                                case 'r' -> ROOK;
                                case 'q' -> QUEEN;
                                case 'k' -> KING;
                                default -> throw new Error("Invalid FEN character: '" + c + "'");
                            };
                    pieces[index] |= pieceColor;
                    piecesBB[pieces[index]] ^= 1L << index;
                    pieceCounts[pieces[index]]++;
                    piecesByColorBB[pieceColor >> 4] ^= 1L << index;
                    file++;
                }
            }
        }

        String ctm = parts[1];
        colorToMove = ctm.equals("w") ? Colors.WHITE : Colors.BLACK;

        String castlingRights = parts[2];
        this.castlingRights = 0;
        if (pieces[4] == W_KING) {
            if (pieces[7] == W_ROOK && castlingRights.contains("K")) this.castlingRights |= 0b1000;
            if (pieces[0] == W_ROOK && castlingRights.contains("Q")) this.castlingRights |=  0b100;
        }
        if (pieces[60] == B_KING) {
            if (pieces[63] == B_ROOK && castlingRights.contains("k")) this.castlingRights |=   0b10;
            if (pieces[56] == B_ROOK && castlingRights.contains("q")) this.castlingRights |=    0b1;
        }

        String enPassantTarget = parts[3];
        if (enPassantTarget.equals("-")) {
            this.enPassantTarget = 0;
        } else {
            char fileChar = enPassantTarget.charAt(0);
            char rankChar = enPassantTarget.charAt(1);

            int file = fileChar - 'a';
            int rank = rankChar - '1';
            this.enPassantTarget = rank * 8 + file;
        }

        String halfMoveClock = parts[4];
        this.halfMoveClock = Integer.parseInt(halfMoveClock);

        String fullMoveNumber = parts[5];
        this.fullMoveNumber = Integer.parseInt(fullMoveNumber);

        // Set hash
        hash = 0;
        for (int i = 0; i < 64; i++) {
            if (pieces[i] == EMPTY_PIECE) continue;
            int pieceType = Piece.type(pieces[i]) - 1;
            int pieceColor = (Piece.getColor(pieces[i]) - 8) / 8 * 6;
            hash ^= zobristCodes[pieceType + pieceColor + i * 12];
        }
        if (colorToMove == Colors.BLACK) hash ^= zobristCodes[768];  // Side to move code
        if ((this.castlingRights & 0b0001) != 0) hash ^= zobristCodes[769];  // White king-side castle
        if ((this.castlingRights & 0b0010) != 0) hash ^= zobristCodes[770];  // White king-side castle
        if ((this.castlingRights & 0b1000) != 0) hash ^= zobristCodes[771];  // Black king-side castle
        if ((this.castlingRights & 0b1000) != 0) hash ^= zobristCodes[772];  // Black king-side castle
        if (this.enPassantTarget != 0 && (this.enPassantTarget % 8) != 0)
            hash ^= zobristCodes[773 + this.enPassantTarget % 8];
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        builder.append("+---+---+---+---+---+---+---+---+\n");
        for (int rank = 7; rank >= 0; rank--) {
            builder.append("|");
            for (int file = 0; file < 8; file++) {
                int piece = pieces[rank * 8 + file];
                builder.append(" ");
                builder.append(Piece.toString(piece));
                builder.append(" |");
            }
            builder.append(" ");
            builder.append(rank + 1);
            builder.append("\n+---+---+---+---+---+---+---+---+");
            if (rank > 0) builder.append("\n");
        }
        builder.append("\n  a   b   c   d   e   f   g   h");
        return builder.toString();
    }

    public String getFen() {
        StringBuilder builder = new StringBuilder(25);

        for (int rank = 7; rank >= 0; rank--) {
            int emptyCount = 0;
            for (int file = 0; file < 8; file++) {
                int piece = pieces[file + rank * 8];

                char pieceSymbol = switch (piece & 0b111) {
                    case PAWN -> 'p';
                    case KNIGHT -> 'n';
                    case BISHOP -> 'b';
                    case ROOK -> 'r';
                    case QUEEN -> 'q';
                    case KING -> 'k';
                    default -> 0;
                };

                if (pieceSymbol == 0) {
                    emptyCount++;
                    continue;
                }

                if (emptyCount > 0) {
                    builder.append(emptyCount);
                    emptyCount = 0;
                }

                int pieceColor = piece >> 4;
                if (pieceColor == 0) pieceSymbol = Character.toUpperCase(pieceSymbol);
                builder.append(pieceSymbol);
            }

            if (emptyCount > 0) builder.append(emptyCount);
            if (rank > 0) builder.append('/');
        }

        builder.append(colorToMove == Colors.WHITE ? " w " : " b ");
        if ((castlingRights & 0b1000) != 0) builder.append('K');
        if ((castlingRights & 0b0100) != 0) builder.append('Q');
        if ((castlingRights & 0b0010) != 0) builder.append('k');
        if ((castlingRights & 0b0001) != 0) builder.append('q');
        if (castlingRights == 0) builder.append("-");
        builder.append(" ");

        if (enPassantTarget == 0) builder.append("-");
        else {
            int file = enPassantTarget % 8;
            int rank = enPassantTarget / 8;
            builder.append(rank + 'a');
            builder.append(file + '1');
        }

        builder.append(" ");
        builder.append(halfMoveClock);
        builder.append(" ");
        builder.append(fullMoveNumber);

        return builder.toString();
    }

    @Override
    public int hashCode() {
        return (int) hash;
    }

    public long getHash() {
        return hash;
    }
}
