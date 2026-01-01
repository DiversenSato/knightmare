package org.diversion;

import org.diversion.engine.Board;
import org.diversion.engine.Magic;
import org.diversion.engine.Move;
import org.diversion.engine.SearchController;
import org.diversion.sci.CommandRequest;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.*;

@SpringBootApplication
@RestController
public class Main {
    private final Logger logger = new Logger(Main.class.getSimpleName());

    Board board = new Board("rnb1k1nr/6p1/1bp1P3/1p1q2Np/4NB2/pPP5/P3B1PP/R2Q1R1K w kq - 0 35");
    SearchController searchController = new SearchController(board);

    public static void main(String[] args) {
        //System.out.println(Magic.findMagic(2, 9, true));
        SpringApplication.run(Main.class, args);
    }

    @PostMapping(value = "/sci", produces = "text/plain")
    @CrossOrigin(origins = "http://localhost:5173")
    public String sci(@RequestBody CommandRequest request) throws InterruptedException {
        String command = request.command();
        logger.log("Received command: " + command);

        if (command.equals("sci")) {
            return "id name knightmare3\nid author Diversion\nsciokay";
        } else if (command.equals("go")) {
            board.positionsEvaluated = 0;

            int score = searchController.startSearch(500);
            logger.log("Score: " + score);
            logger.log("Positions evaluated: " + board.positionsEvaluated);

            String bestMove = Move.toString(searchController.getBestMove());
            logger.log("bestmove " + bestMove);
            return bestMove;
        } else if (command.startsWith("position fen ")) {
            board.loadFEN(command.substring(13));
            return "";
        } else if (command.equals("d") || command.equals("display")) {
            logger.log(board);
            return board.toString() +
                    "\n" +
                    "Fen: " +
                    board.getFen();
        }

        logger.log("Unknown command");
        return "";
    }
}
