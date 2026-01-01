package org.diversion;

import org.diversion.engine.Board;
import org.diversion.engine.Move;
import org.diversion.engine.SearchController;

import java.util.Scanner;

public class Repl {
    private static final Logger logger = new Logger(Main.class.getSimpleName());

    static final Board board = new Board("rnb1k1nr/6p1/1bp1P3/1p1q2Np/4NB2/pPP5/P3B1PP/R2Q1R1K w kq - 0 35");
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
        }else if (command.startsWith("position fen ")) {
            board.loadFEN(command.substring(13));
        } else if (command.equals("d") || command.equals("display")) {
            System.out.println(board +
                    "\n" +
                    "Fen: " +
                    board.getFen());
        }
    }
}
