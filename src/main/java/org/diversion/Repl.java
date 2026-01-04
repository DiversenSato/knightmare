package org.diversion;

import org.diversion.engine.Bitboards;
import org.diversion.engine.Board;
import org.diversion.engine.movement.Move;
import org.diversion.engine.SearchController;

import java.util.Scanner;

import static org.diversion.engine.Piece.W_PAWN;

public class Repl {
    private static final Logger logger = new Logger(Main.class.getSimpleName());

    static final Board board = new Board("rnb3n1/4k3/1bpNP1Q1/1p6/4N3/pPP5/P5PP/R4R1K b - - 0 42");
    static final SearchController searchController = new SearchController(board);

    public static void main(String[] args) {
        System.out.println("Knightmare 0.3.0 by Diversion");

        Scanner scanner = new Scanner(System.in);

        while (true) {
            String command = scanner.nextLine();

            if (command.stripLeading().equals("exit")) break;

            try {
                executeCommand(command);
            } catch (InterruptedException e) {
                logger.log("Command execution interrupted");
            }
        }

        scanner.close();
    }

    static void executeCommand(String command) throws InterruptedException {
        if (command.equals("sci")) {
            System.out.println("id name knightmare3\nid author Diversion\nsciokay");
        } else if (command.startsWith("go movetime ")) {
            board.positionsEvaluated = 0;

            searchController.startSearch(Integer.parseInt(command.substring(12)));

            String bestMove = Move.toString(searchController.getBestMove());
            System.out.println("bestmove " + bestMove);
        } else if (command.startsWith("go depth ")) {
            board.positionsEvaluated = 0;

            searchController.searchDepth(Integer.parseInt(command.substring(9)));

            String bestMove = Move.toString(searchController.getBestMove());
            System.out.println("bestmove " + bestMove);
        } else if (command.startsWith("perft ")) {
            int depth = Integer.parseInt(command.substring(6));
            int nodes = board.moveGenerator.divide(depth, 0);
            System.out.println("\nNodes searched: " + nodes);
        } else if (command.startsWith("position fen ")) {
            board.loadFEN(command.substring(13));
        } else if (command.equals("d") || command.equals("display")) {
            System.out.println(board +
                    "\n" +
                    "Fen: " +
                    board.getFen());
        } else if (command.equals("diagnostics")) {
            System.out.println("White pawns:");
            Bitboards.printBitboard(board.pieces[W_PAWN]);
        } else if (command.startsWith("encode ")) {
            String move = command.substring(7);
            int fromFile = move.charAt(0) - 'a';
            int fromRank = Character.getNumericValue(move.charAt(1)) - 1;
            int toFile = move.charAt(2) - 'a';
            int toRank = Character.getNumericValue(move.charAt(3)) - 1;

            int fromSquare = fromRank * 8 + fromFile;
            int toSquare = toRank * 8 + toFile;

            short[] legalMoves = board.moveGenerator.generateLegalMoves();

            for (int legalMove : legalMoves) {
                if (Move.fromIndex(legalMove) == fromSquare && Move.toIndex(legalMove) == toSquare) {
                    System.out.println("Encoded move: " + legalMove);
                    return;
                }
            }

            System.out.println("Move not found among legal moves.");
        }
    }
}
