package sudoku.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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

/** The game workflows, run with a scripted view and no Swing. */
class GameControllerTest {

    @TempDir
    Path dataDir;

    private GameState state;
    private GameFacade facade;
    private ScriptedView view;
    private GameController controller;

    @BeforeEach
    void setUp() throws IOException {
        StringBuilder json = new StringBuilder("{\"grid\":[");
        for (int r = 0; r < 9; r++) {
            json.append(Arrays.toString(TestBoards.SOLVED[r])).append(r < 8 ? "," : "");
        }
        Files.createDirectories(dataDir.resolve("grids"));
        Files.writeString(dataDir.resolve("grids/prototype.json"), json.append("]}"));

        GameStorage storage = new GameStorage(dataDir);
        state = new GameState();
        facade = new GameFacade(state, storage,
                new ScratchPuzzleCreator(new BoardGenerator(new Random(3)), new Solver(), new Random(3)),
                new PrototypePuzzleCreator(storage.loadPrototypeGrid(), new Solver(), new Random(4)));
        view = new ScriptedView();
        controller = new GameController(facade, state, ScriptedView.IMMEDIATE);
        controller.setView(view);
    }

    private void startKnownGameWithAnEntry() {
        facade.startGame(new Puzzle(TestBoards.solved(), Board.fromGivens(TestBoards.UNIQUE_PUZZLE), Difficulty.EASY));
        state.select(0, 2);
        state.enterDigit(4);
    }

    // ---------- New and quick game, requirement 7 ----------

    @Test
    void newGameWithNoProgressStartsWithoutAsking() {
        controller.newGame(Difficulty.MEDIUM);

        assertEquals(0, view.confirmCount);
        assertTrue(state.isLoaded());
        assertEquals(52, state.getBoard().emptyCount());
        assertEquals("New Medium game.", view.lastStatus());
        assertEquals(List.of(true, false), view.busyChanges, "busy while generating, then not");
    }

    @Test
    void declinedConfirmationKeepsTheCurrentGame() {
        startKnownGameWithAnEntry();
        Puzzle before = state.getPuzzle();
        view.discardAnswer = false;

        controller.quickGame(Difficulty.HARD);

        assertEquals(1, view.confirmCount);
        assertSame(before, state.getPuzzle());
        assertEquals(4, state.getValue(0, 2));
        assertTrue(view.busyChanges.isEmpty(), "nothing was started");
    }

    @Test
    void acceptedConfirmationReplacesTheGame() {
        startKnownGameWithAnEntry();
        controller.quickGame(Difficulty.HARD);

        assertEquals(1, view.confirmCount);
        assertEquals(Difficulty.HARD, state.getPuzzle().getDifficulty());
        assertFalse(state.hasUnfinishedProgress());
        assertEquals("Quick Hard game.", view.lastStatus());
    }

    // ---------- Save and resume ----------

    @Test
    void saveShowsTheIdAndResumeLoadsTheChosenSave() {
        startKnownGameWithAnEntry();
        controller.save();
        String status = view.lastStatus();
        assertTrue(status.startsWith("Saved as "), status);
        String id = status.substring("Saved as ".length(), status.length() - 1);

        controller.quickGame(Difficulty.EASY);  // play something else (confirmed)
        view.saveChoice = id;
        controller.resume();

        assertEquals(4, state.getValue(0, 2));
        assertEquals("Resumed " + id + ".", view.lastStatus());
    }

    @Test
    void savingWithNoGameShowsAnError() {
        controller.save();
        assertEquals(1, view.errors.size());
        assertTrue(view.errors.get(0).startsWith("Could not save the game"));
    }

    @Test
    void resumeWithNoSavesSaysSo() {
        controller.resume();
        assertEquals(List.of("There are no saved games yet."), view.messages);
        assertFalse(state.isLoaded());
    }

    @Test
    void cancellingTheSaveChoiceChangesNothing() {
        startKnownGameWithAnEntry();
        controller.save();
        view.saveChoice = null;
        controller.resume();
        assertEquals(0, view.confirmCount);
        assertTrue(view.busyChanges.isEmpty());
    }

    @Test
    void aDamagedSaveShowsAnErrorAndKeepsTheCurrentGame() throws IOException {
        startKnownGameWithAnEntry();
        Files.createDirectories(dataDir.resolve("saves"));
        Files.writeString(dataDir.resolve("saves/2026-01-01_00-00-00.json"), "{ broken");
        Puzzle before = state.getPuzzle();

        view.saveChoice = "2026-01-01_00-00-00";
        controller.resume();

        assertSame(before, state.getPuzzle());
        assertEquals(1, view.errors.size());
        assertEquals("Something went wrong; the current game was kept.", view.lastStatus());
        assertEquals(List.of(true, false), view.busyChanges, "controls come back after a failure");
        assertFalse(controller.isBusy());
    }

    // ---------- Hints, undo, redo ----------

    @Test
    void hintExplainsWhereTheDigitCameFrom() {
        facade.startGame(new Puzzle(TestBoards.solved(), Board.fromGivens(TestBoards.UNIQUE_PUZZLE), Difficulty.EASY));
        controller.hint();
        assertEquals("Select an empty cell first, then press Hint.", view.lastStatus());

        state.select(0, 0);
        controller.hint();
        assertEquals("Hints only work on an empty cell.", view.lastStatus());

        state.select(0, 2);
        controller.hint();
        assertTrue(view.lastStatus().startsWith("Hint: 4 ("), view.lastStatus());
        assertTrue(state.isLocked(0, 2));
    }

    @Test
    void undoAndRedoGoToTheGame() {
        startKnownGameWithAnEntry();
        controller.undo();
        assertEquals(0, state.getValue(0, 2));
        controller.redo();
        assertEquals(4, state.getValue(0, 2));
    }

    // ---------- While a game is loading ----------

    @Test
    void requestsAreIgnoredWhileAGameIsLoading() {
        List<Runnable> pending = new ArrayList<>();
        TaskRunner later = new TaskRunner() {
            @Override
            public <T> void run(Callable<T> slow, Consumer<T> onSuccess, Consumer<Throwable> onFailure,
                                Runnable always) {
                pending.add(() -> ScriptedView.IMMEDIATE.run(slow, onSuccess, onFailure, always));
            }
        };
        controller = new GameController(facade, state, later);
        controller.setView(view);

        controller.newGame(Difficulty.EASY);
        assertTrue(controller.isBusy());
        controller.quickGame(Difficulty.HARD);
        controller.newGame(Difficulty.HARD);
        assertEquals(1, pending.size(), "only one game is generated at a time");

        pending.get(0).run();
        assertFalse(controller.isBusy());
        assertEquals(Difficulty.EASY, state.getPuzzle().getDifficulty());
    }

    @Test
    void aViewIsRequired() {
        GameController noView = new GameController(facade, state, ScriptedView.IMMEDIATE);
        assertThrows(IllegalStateException.class, () -> noView.newGame(Difficulty.EASY));
        assertThrows(IllegalArgumentException.class, () -> noView.setView(null));
    }
}
