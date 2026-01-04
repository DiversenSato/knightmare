package org.diversion.engine;

import org.diversion.engine.movement.Move;

import java.io.File;
import java.util.HashMap;
import java.util.Objects;
import java.util.Scanner;

public class Search extends Thread {
    final Board board;
    private final TranspositionTable transpositionTable = new TranspositionTable(32 * 1024 * 1024);
    private final RepetitionTable repetitionTable = new RepetitionTable(256);
    public static final HashMap<Long, Integer> openingbook = new HashMap<>();
    private final int[][] killerMoves = new int[256][2];

    private int bestMoveThisSearch = 0;
    private int bestScoreThisSearch = 0;
    private int nodesSearched = 0;

    private int bestMove = 0;
    private int bestScore = 0;
    public static final int MATE_SCORE = 100000;

    protected boolean stopSignal = false;

    static {
        File openingBookFile = new File(Objects.requireNonNull(Search.class.getResource("openings.txt")).getFile());
        try (Scanner scanner = new Scanner(openingBookFile) ) {
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine();
                if (line.isBlank() || line.startsWith("#")) continue;

                String[] parts = line.split(" ");
                int move = Integer.parseInt(parts[0]);
                long hash = Zobrist.fenToHash(line.substring(parts[0].length() + 1));
                openingbook.put(hash, move);
            }
        } catch (Exception e) {
            System.out.println("Could not load opening book: " + e.getMessage());
        }
    }

    public Search(Board board) {
        this.board = board;
    }

    @Override
    public void run() {
        startSearch();
    }

    public void startSearch() {
        if (openingbook.containsKey(board.getHash())) {
            bestMove = openingbook.get(board.getHash());
            bestScore = 0;
            System.out.println("info using opening book");
            return;
        }

        for (int depth = 1; depth < 100; depth++) {
            bestMoveThisSearch = 0;
            bestScoreThisSearch = Integer.MIN_VALUE + 1;

            long startTime = System.nanoTime();
            negamax(depth);
            long elapsedTime = System.nanoTime() - startTime;

            if (bestMoveThisSearch != 0) {
                bestMove = bestMoveThisSearch;
                bestScore = bestScoreThisSearch;
            }

            if (Math.abs(bestScore) >= MATE_SCORE - 1000) {
                System.out.println("info depth " + depth + " score mate " + getCheckmateScore(bestScore));
                break;
            }

            System.out.println("info depth " + depth + " score cp " + bestScore + " ms " + elapsedTime / 1_000_000);
            if (stopSignal) break;
        }
    }

    public void startDepth(int maxDepth) {
        if (openingbook.containsKey(board.getHash())) {
            bestMove = openingbook.get(board.getHash());
            bestScore = 0;
            System.out.println("info using opening book");
            return;
        }

        nodesSearched = 0;
        long startTime = System.nanoTime();

        for (int depth = 1; depth <= maxDepth; depth++) {
            bestMoveThisSearch = 0;

            negamax(depth);

            if (bestMoveThisSearch != 0) {
                bestMove = bestMoveThisSearch;
                bestScore = bestScoreThisSearch;
            }

            if (Math.abs(bestScore) >= MATE_SCORE - 1000) {
                System.out.println("info depth " + depth + " score mate " + getCheckmateScore(bestScore));
                break;
            }

            System.out.println("info depth " + depth + " score cp " + bestScore);
        }

        long elapsedTime = System.nanoTime() - startTime;
        System.out.println("info nodes " + nodesSearched + " ms " + elapsedTime / 1_000_000);
    }

    public int negamax(int depth) {
        return negamax(depth, 0, -Integer.MAX_VALUE, Integer.MAX_VALUE, 0);
    }

    private int calculateExtensions(int move, int numExtensions) {
        if (numExtensions > 16) return 0;
        int extensions = 0;
        int toSquare = Move.toIndex(move);

        if (board.isInCheck()) {
            extensions++;
        } else if ((board.pieces[toSquare] & 7) == Piece.PAWN && (Move.toIndex(move) / 8 == 1 || Move.toIndex(move) / 8 == 6)) {
            // About to promote
            extensions++;
        }

        return extensions;
    }

    private int negamax(int depth, int depthFromRoot, int alpha, int beta, int numExtensions) {
        if (stopSignal) return 0;

        if (depthFromRoot > 0) {
            if (board.halfMoveClock >= 100) {
                return 0; // draw by fifty-move rule
            }
            if (repetitionTable.contains(board.getHash())) {
                return 0; // draw by repetition
            }

            alpha = Math.max(alpha, -MATE_SCORE + depthFromRoot);
            beta = Math.min(beta, MATE_SCORE - depthFromRoot);
            if (alpha >= beta) {
                return alpha;
            }
        }

        TTEntry ttEntry = transpositionTable.get(board.getHash(), depth);
        if (ttEntry != null) {
            switch (ttEntry.type()) {
                case EXACT -> {
                    if (depthFromRoot == 0) {
                        bestMoveThisSearch = ttEntry.bestMove();
                        bestScoreThisSearch = ttEntry.score();
                    }
                    return ttEntry.score();
                }
                case LOWERBOUND -> alpha = Math.max(alpha, ttEntry.score());
                case UPPERBOUND -> beta = Math.min(beta, ttEntry.score());
            }

            if (alpha >= beta) {
                return ttEntry.score();
            }
        }

        if (depth == 0) return quiesce(alpha, beta, depthFromRoot);

        short[] moves = board.moveGenerator.generateLegalMoves();
        if (moves.length == 0) {
            if (board.isInCheck()) {
                return -(MATE_SCORE - depthFromRoot);
            } else {
                bestMoveThisSearch = 0;
                return 0; // stalemate
            }
        }

        int ttBestMove = ttEntry != null ? ttEntry.bestMove() : 0;
        sortMoves(moves, depth, depthFromRoot == 0 ? bestMove : ttBestMove);
        int bestMoveThisPosition = 0;

        for (short move : moves) {
            BoardState previousState = board.makeMove(move);
            int extension = calculateExtensions(move, numExtensions);
            int eval = -negamax(depth - 1 + extension, depthFromRoot + 1, -beta, -alpha, numExtensions + extension);
            board.undoMove(move, previousState);

            if (stopSignal) return 0;

            if (eval >= beta) {
                transpositionTable.put(board.getHash(), move, depth, eval, TTNodeType.LOWERBOUND);

                storeKillerMove(move, depth);
                return beta;
            }

            if (eval > alpha) {
                alpha = eval;
                bestMoveThisPosition = move;

                if (depthFromRoot == 0) {
                    bestMoveThisSearch = move;
                    bestScoreThisSearch = eval;
                }
            }
        }

        transpositionTable.put(board.getHash(), bestMoveThisPosition, depth, alpha, alpha <= beta ? TTNodeType.EXACT : TTNodeType.UPPERBOUND);

        return alpha;
    }

    boolean isCheckmateScore(int score) {
        return Math.abs(score) >= MATE_SCORE - 1000;
    }

    int getCheckmateScore(int score) {
        if (score > 0) {
            return (MATE_SCORE - score + 1) / 2;
        } else {
            return -(MATE_SCORE + score + 1) / 2;
        }
    }

    public int quiesce(int alpha, int beta, int depthFromRoot) {
        nodesSearched++;
        int standPat = board.evaluater.evaluate();
        if (standPat >= beta) return beta;
        if (standPat > alpha) alpha = standPat;

        short[] moves = board.moveGenerator.generateLegalMoves(false);

        sortMoves(moves, 0, this.bestMove);

        for (short move : moves) {
            BoardState previousState = board.makeMove(move);
            int score = -quiesce(-beta, -alpha, depthFromRoot + 1);
            board.undoMove(move, previousState);

            if (score >= beta) return beta;
            if (score > alpha) alpha = score;
        }

        return alpha;
    }

    private void storeKillerMove(int move, int depth) {
        if (Move.isCapture(move)) return;

        if (killerMoves[depth][0] != move) {
            killerMoves[depth][1] = killerMoves[depth][0];
            killerMoves[depth][0] = move;
        }
    }

    private int scoreMove(short move, int depth, int pvMove) {
        if (move == pvMove) return 10000;

        if (Move.isCapture(move)) {
            int victim = board.pieces[Move.toIndex(move)]; // Move.capturedType(move);
            int attacker = board.pieces[Move.toIndex(move)]; // Move.movedType(move);
            return Evaluater.getPieceValue(victim) * 10 - Evaluater.getPieceValue(attacker);
        }

        if (move == killerMoves[depth][0]) return 8000;
        if (move == killerMoves[depth][1]) return 7000;

        return 0;
    }

    private void sortMoves(short[] moves, int depth, int pvMove) {
        int[] scores = new int[moves.length];

        for (int i = 0; i < moves.length; i++) {
            scores[i] = scoreMove(moves[i], depth, pvMove);
        }

        for (int i = 0; i < moves.length - 1; i++) {
            for (int j = i + 1; j < moves.length; j++) {
                if (scores[j] > scores[i]) {
                    int tempScore = scores[i];
                    scores[i] = scores[j];
                    scores[j] = tempScore;

                    short tempMove = moves[i];
                    moves[i] = moves[j];
                    moves[j] = tempMove;
                }
            }
        }
    }

    public int getBestMove() { return bestMove; }
    public int getBestScore() { return bestScore; }
}
