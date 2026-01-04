package org.diversion.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MoveGeneratorTest {
    @Test
    public void performanceTest1() {
        Board board = new Board();

        int[][] expectedCounts = {
                {1, 20},
                {2, 400},
                {3, 8_902},
                {4, 197_281},
                {5, 4_865_609},
                {6, 119_060_324},
        };

        assertFalse(executePerformanceTest(board, expectedCounts));
    }

    @Test
    public void performanceTest2() {
        Board board = new Board("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1");

        int[][] expectedCounts = {
                {1, 48},
                {2, 2_039},
                {3, 97_862},
                {4, 4_085_603},
                {5, 193_690_690},
        };

        assertFalse(executePerformanceTest(board, expectedCounts));
    }

    @Test
    public void performanceTest3() {
        Board board = new Board("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1");

        int[][] expectedCounts = {
                {1, 14},
                {2, 191},
                {3, 2_812},
                {4, 43_238},
                {5, 674_624},
                {6, 11_030_083},
                {7, 178_633_661},
        };

        assertFalse(executePerformanceTest(board, expectedCounts));
    }

    @Test
    public void performanceTest4() {
        Board board = new Board("r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1");

        int[][] expectedCounts = {
                {0, 1},
                {1, 6},
                {2, 264},
                {3, 9467},
                {4, 422333},
                {5, 15_833_292},
        };

        assertFalse(executePerformanceTest(board, expectedCounts));
    }

    @Test
    public void performanceTest5() {
        Board board = new Board("rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R w KQ - 1 8");

        int[][] expectedCounts = {
                {1, 44},
                {2, 1_486},
                {3, 62_379},
                {4, 2_103_487},
                {5, 89_941_194},
        };

        assertFalse(executePerformanceTest(board, expectedCounts));
    }

    @Test
    public void performanceTest6() {
        Board board = new Board("r4rk1/1pp1qppp/p1np1n2/2b1p1B1/2B1P1b1/P1NP1N2/1PP1QPPP/R4RK1 w - - 0 10");

        int[][] expectedCounts = {
                {1, 46},
                {2, 2_079},
                {3, 89_890},
                {4, 3_894_594},
                {5, 164_075_551},
        };

        assertFalse(executePerformanceTest(board, expectedCounts));
    }

    @Test
    public void performanceTest7() {
        Board board = new Board("rnb1k1nr/6p1/1bp1P3/1p1q2Np/4NB2/pPP5/P3B1PP/R2Q1R1K w kq - 0 35");

        int[][] expectedCounts = {
                {1, 45},
                {2, 1906},
                {3, 86863},
                {4, 3492953},
                {5, 159683602},
        };

        assertFalse(executePerformanceTest(board, expectedCounts));
    }

    private boolean executePerformanceTest(Board board, int[][] expectedCounts) {
        System.out.println(board.getFen());

        boolean failed = false;

        for (int[] count : expectedCounts) {
            int depth = count[0];
            int expectedCount = count[1];

            long startTime = System.nanoTime();
            int actualCount = board.moveGenerator.performanceTest(depth, 0);
            long elapsedTime = System.nanoTime() - startTime;

            if (expectedCount == actualCount) {
                System.out.println("Depth: " + depth + " Nodes: " + actualCount + " Time: " + elapsedTime / 1_000_000 + " ms Passed");
            } else {
                failed = true;
                System.out.println("Depth: " + depth + " Nodes: " + actualCount + " Time: " + elapsedTime / 1_000_000 + " ms Test failed (expected " + expectedCount + ")");
            }

        }

        System.out.println();
        return failed;
    }
}
