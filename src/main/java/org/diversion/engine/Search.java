package org.diversion.engine;

public class Search extends Thread {
    final Board board;
    private final TranspositionTable transpositionTable = new TranspositionTable(8 * 1024 * 1024);
    private final int[][] killerMoves = new int[64][2];

    private int bestMoveThisSearch = 0;
    private int bestScoreThisSearch = 0;
    private int nodesSearched = 0;

    private int bestMove = 0;
    private int bestScore = 0;
    public static final int MATE_SCORE = 100000;

    protected boolean stopSignal = false;

    public Search(Board board) {
        this.board = board;
    }

    @Override
    public void run() {
        startSearch();
    }

    public void startSearch() {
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

            System.out.println("info depth " + depth + " score cp " + bestScore + " ms " + elapsedTime / 1_000_000);
            if (stopSignal) break;
        }
    }

    public void startDepth(int maxDepth) {
        nodesSearched = 0;
        long startTime = System.nanoTime();

        for (int depth = 1; depth <= maxDepth; depth++) {
            bestMoveThisSearch = 0;

            negamax(depth);

            if (bestMoveThisSearch != 0) {
                bestMove = bestMoveThisSearch;
                bestScore = bestScoreThisSearch;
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

        if (board.isInCheck()) {
            extensions++;
        } else if (Move.movedType(move) == Piece.PAWN && (Move.toIndex(move) / 8 == 1 || Move.toIndex(move) / 8 == 6)) {
            // About to promote
            extensions++;
        }

        return extensions;
    }

    private int negamax(int depth, int depthFromRoot, int alpha, int beta, int numExtensions) {
        if (stopSignal) return 0;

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

        if (depth == 0) return quiesce(alpha, beta);

        int[] moves = board.moveGenerator.generateLegalMoves();
        if (moves.length == 0) {
            if (board.isInCheck()) {
                return -(MATE_SCORE + depth);
            } else {
                bestMoveThisSearch = 0;
                return 0; // stalemate
            }
        }

        int ttBestMove = ttEntry != null ? ttEntry.bestMove() : 0;
        sortMoves(moves, depth, depthFromRoot == 0 ? bestMove : ttBestMove);

        for (int move : moves) {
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
                bestMoveThisSearch = depthFromRoot == 0 ? move : bestMoveThisSearch;
                bestScoreThisSearch = depthFromRoot == 0 ? eval : bestScoreThisSearch;
            }
        }

        transpositionTable.put(board.getHash(), bestMoveThisSearch, depth, alpha, alpha <= beta ? TTNodeType.EXACT : TTNodeType.UPPERBOUND);

        return alpha;
    }

    public int quiesce(int alpha, int beta) {
        nodesSearched++;
        int standPat = board.evaluater.evaluate();
        if (standPat >= beta) return beta;
        if (standPat > alpha) alpha = standPat;

        int[] moves = board.moveGenerator.generateLegalMoves(false);

        sortMoves(moves, 0, this.bestMove);

        for (int move : moves) {
            BoardState previousState = board.makeMove(move);
            int score = -quiesce(-beta, -alpha);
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

    private int scoreMove(int move, int depth, int pvMove) {
        if (move == pvMove) return 10000;

        if (Move.isCapture(move)) {
            int victim = Move.capturedType(move);
            int attacker = Move.movedType(move);
            return Evaluater.getPieceValue(victim) * 10 - Evaluater.getPieceValue(attacker);
        }

        if (move == killerMoves[depth][0]) return 8000;
        if (move == killerMoves[depth][1]) return 7000;

        return 0;
    }

    private void sortMoves(int[] moves, int depth, int pvMove) {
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

                    int tempMove = moves[i];
                    moves[i] = moves[j];
                    moves[j] = tempMove;
                }
            }
        }
    }

    public int getBestMove() { return bestMove; }
    public int getBestScore() { return bestScore; }
}
