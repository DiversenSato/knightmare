package org.diversion.engine;

public class SearchController extends Thread {
    private final Board board;
    private int bestMove = 0;

    public SearchController(Board board) {
        this.board = board;
    }

    public int startSearch(int maxMs) throws InterruptedException {
        Search searcher = new Search(board);
        searcher.start();
        sleep(maxMs);
        searcher.stopSignal = true;

        searcher.join();

        bestMove = searcher.getBestMove();
        return searcher.getBestScore();
    }

    public int searchDepth(int depth) {
        Search searcher = new Search(board);
        searcher.startDepth(depth);
        bestMove = searcher.getBestMove();
        return searcher.getBestScore();
    }

    public int getBestMove() {
        return bestMove;
    }
}
