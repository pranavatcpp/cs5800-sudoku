package sudoku.acceptance;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Random;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import sudoku.engine.BoardGenerator;
import sudoku.engine.Solver;
import sudoku.engine.creation.PrototypePuzzleCreator;
import sudoku.engine.creation.ScratchPuzzleCreator;
import sudoku.facade.GameFacade;
import sudoku.model.Board;
import sudoku.model.Difficulty;
import sudoku.model.Puzzle;
import sudoku.model.TestBoards;
import sudoku.state.GameState;
import sudoku.storage.GameStorage;
import sudoku.ui.InputHandler;

/**
 * Acceptance tests drive the app the way the UI does, through the
 * {@link GameFacade}, {@link GameState} and {@link InputHandler}, without opening
 * a window. Each test has its own temporary data folder.
 */
abstract class AcceptanceTestBase {

    @TempDir
    Path dataDir;

    GameStorage storage;
    GameState game;
    GameFacade facade;
    InputHandler keyboard;

    @BeforeEach
    void startApp() throws IOException {
        StringBuilder json = new StringBuilder("{\"grid\":[");
        for (int r = 0; r < 9; r++) {
            json.append(Arrays.toString(TestBoards.SOLVED[r])).append(r < 8 ? "," : "");
        }
        Files.createDirectories(dataDir.resolve("grids"));
        Files.writeString(dataDir.resolve("grids/prototype.json"), json.append("]}"));

        storage = new GameStorage(dataDir);
        game = new GameState(storage);
        facade = new GameFacade(game, storage,
                new ScratchPuzzleCreator(new BoardGenerator(new Random(11)), new Solver(), new Random(11)),
                new PrototypePuzzleCreator(storage.loadPrototypeGrid(), new Solver(), new Random(12)));
        keyboard = new InputHandler(game);
    }

    /** Starts a new game the way the New Game button does (both halves). */
    void startNewGame(Difficulty difficulty) {
        facade.startGame(facade.createNewPuzzle(difficulty));
    }

    /** Starts a quick game the way the Quick Game button does. */
    void startQuickGame(Difficulty difficulty) {
        facade.startGame(facade.createQuickPuzzle(difficulty));
    }

    /** Starts the well-known puzzle, so tests know exactly which cells are empty. */
    void startKnownGame() {
        facade.startGame(new Puzzle(TestBoards.solved(), Board.fromGivens(TestBoards.UNIQUE_PUZZLE),
                Difficulty.EASY));
    }

    /** Clicks a cell and types a digit key. */
    void click(int row, int col) {
        keyboard.handleCellClick(row, col);
    }

    void press(int keyCode) {
        keyboard.handleKeyCode(keyCode);
    }

    int[] firstEmptyCell() {
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                if (game.getValue(r, c) == 0) {
                    return new int[]{r, c};
                }
            }
        }
        throw new AssertionError("no empty cell");
    }

    /** Fills every unlocked cell with the solution, using the keyboard. */
    void typeTheSolution() {
        Board solution = game.getPuzzle().getSolution();
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                if (!game.isLocked(r, c)) {
                    click(r, c);
                    press(java.awt.event.KeyEvent.VK_0 + solution.getCell(r, c).getValue());
                }
            }
        }
    }
}
