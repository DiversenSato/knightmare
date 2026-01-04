package org.diversion.engine;

import org.diversion.engine.movement.Move;
import org.junit.jupiter.api.Test;

import static org.diversion.engine.Piece.*;

public class BoardTest {
    @Test
    void givenPosition_whenUndoingPawnMove_thenNetZero() {
        String initialPosition = "rnb1k1nr/6p1/1bp1P3/1p1q2Np/4NB2/pPP5/P3B1PP/R2Q1R1K w - - 0 35";
        Board board = new Board(initialPosition);

        short move1 = Move.create(18, 26, PAWN);
        short move2 = Move.create(33, 25, PAWN);
        var state1 = board.makeMove(move1);
        var state2 = board.makeMove(move2);
        board.undoMove(move2, state2);
        board.undoMove(move1, state1);

        assert board.getFen().equals(initialPosition);
    }

    @Test
    void givenPosition_whenSearchingDepth2_thenNetZero() {
        String initialPosition = "8/8/8/1p6/2P5/8/8/7K w - - 1 1";
        Board board = new Board(initialPosition);
        Search searcher = new Search(board);

        searcher.negamax(2);

        assert board.getFen().equals(initialPosition);
    }

    @Test
    public void givenPawns_whenSearching_thenNetZero() {
        String initialPosition = "8/8/8/8/8/p7/3P4/8 w - - 0 35";
        Board board = new Board(initialPosition);
        Search searcher = new Search(board);

        searcher.negamax(2);

        assert (board.getFen().equals(initialPosition));
    }

    @Test
    public void search_itShouldNotChangeTheHash() {
        Board board = new Board("4k3/8/2p5/1p6/8/8/4B3/7K w - - 0 35");
        long initialHash = board.getHash();
        System.out.println(initialHash);

        Search searcher = new Search(board);
        searcher.negamax(2);

        assert board.getHash() == initialHash;
    }
}
