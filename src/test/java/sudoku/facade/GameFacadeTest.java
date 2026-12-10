package sudoku.facade;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sudoku.engine.BoardGenerator;
import sudoku.engine.Solver;
import sudoku.engine.creation.PrototypePuzzleCreator;
import sudoku.engine.creation.ScratchPuzzleCreator;
import sudoku.model.CellOrigin;
import sudoku.model.Difficulty;
import sudoku.model.Puzzle;
import sudoku.model.TestBoards;
import sudoku.state.GameObserver;
import sudoku.state.GameState;
import sudoku.storage.GameStorage;
import sudoku.storage.SavedGame;
import sudoku.storage.StorageException;

class GameFacadeTest {

    @TempDir
    Path dataDir;

    private GameStorage storage;
    private GameState state;
    private GameFacade facade;
    private final List<String> events = new ArrayList<>();

    @BeforeEach
    void setUp() throws IOException {
        StringBuilder json = new StringBuilder("{\"grid\":[");
        for (int r = 0; r < 9; r++) {
            json.append(Arrays.toString(TestBoards.SOLVED[r])).append(r < 8 ? "," : "");
        }
        Files.createDirectories(dataDir.resolve("grids"));
        Files.writeString(dataDir.resolve("grids/prototype.json"), json.append("]}"));

        storage = new GameStorage(dataDir);
        state = new GameState();
        facade = new GameFacade(state, storage,
                new ScratchPuzzleCreator(new BoardGenerator(new Random(1)), new Solver(), new Random(1)),
                new PrototypePuzzleCreator(storage.loadPrototypeGrid(), new Solver(), new Random(2)));
        state.addObserver(new GameObserver() {
            @Override
            public void onGameLoaded(GameState s) {
                events.add("loaded");
            }

            @Override
            public void onBoardChanged(GameState s) {
                events.add("board");
            }
        });
    }

    // ---------- Slow half: never touches Game State ----------

    @Test
    void createNewPuzzleDoesNotTouchGameStateAndStoresTheBoard() {
        Puzzle puzzle = facade.createNewPuzzle(Difficulty.MEDIUM);

        assertEquals(52, puzzle.getStart().emptyCount());
        assertFalse(state.isLoaded());
        assertTrue(events.isEmpty());
        List<?> stored = storage.loadCompletedGrids();
        assertEquals(1, stored.size());
    }

    @Test
    void createQuickPuzzleUsesThePrototypeAndDoesNotTouchGameState() {
        Puzzle puzzle = facade.createQuickPuzzle(Difficulty.EASY);

        assertArrayEquals(TestBoards.SOLVED, puzzle.getSolution().toValues());
        assertEquals(45, puzzle.getStart().emptyCount());
        assertFalse(state.isLoaded());
        assertTrue(events.isEmpty());
    }

    @Test
    void loadSaveDoesNotTouchGameState() {
        facade.startGame(facade.createQuickPuzzle(Difficulty.EASY));
        String id = facade.saveGame(LocalDateTime.of(2026, 1, 1, 9, 0, 0));
        events.clear();
        state.load(facade.createQuickPuzzle(Difficulty.HARD)); // a different game is now loaded
        events.clear();

        SavedGame saved = facade.loadSave(id);

        assertEquals(Difficulty.EASY, saved.getPuzzle().getDifficulty());
        assertEquals(Difficulty.HARD, state.getPuzzle().getDifficulty(), "state unchanged");
        assertTrue(events.isEmpty());
    }

    // ---------- Fast half: loads Game State ----------

    @Test
    void startGameLoadsThePuzzleAndNotifiesObservers() {
        Puzzle puzzle = facade.createNewPuzzle(Difficulty.HARD);
        facade.startGame(puzzle);

        assertTrue(state.isLoaded());
        assertArrayEquals(puzzle.getStart().toValues(), state.getBoard().toValues());
        assertEquals(List.of("loaded"), events);
    }

    @Test
    void resumeGameRestoresEntriesAndLockedHints() {
        facade.startGame(facade.createQuickPuzzle(Difficulty.EASY));
        int[] empty = firstEmptyCell();
        state.select(empty[0], empty[1]);
        state.applyHint();
        int[] other = firstEmptyCell();
        state.select(other[0], other[1]);
        state.enterDigit(TestBoards.SOLVED[other[0]][other[1]]);
        int[][] boardBefore = state.getBoard().toValues();
        String id = facade.saveGame(LocalDateTime.of(2026, 1, 2, 9, 0, 0));

        facade.startGame(facade.createNewPuzzle(Difficulty.HARD)); // play something else
        events.clear();
        facade.resumeGame(facade.loadSave(id));

        assertArrayEquals(boardBefore, state.getBoard().toValues());
        assertEquals(CellOrigin.HINT, state.getOrigin(empty[0], empty[1]));
        assertEquals(CellOrigin.USER, state.getOrigin(other[0], other[1]));
        assertEquals(List.of("loaded"), events);
    }

    @Test
    void listSavesShowsEverySaveNewestFirst() {
        facade.startGame(facade.createQuickPuzzle(Difficulty.EASY));
        facade.saveGame(LocalDateTime.of(2026, 1, 1, 9, 0, 0));
        facade.saveGame(LocalDateTime.of(2026, 1, 3, 9, 0, 0));
        assertEquals(List.of("2026-01-03_09-00-00", "2026-01-01_09-00-00"), facade.listSaves());
    }

    @Test
    void saveGameWritesTheCurrentGameAndNeedsALoadedGame() {
        assertThrows(IllegalStateException.class, () -> facade.saveGame());

        facade.startGame(facade.createQuickPuzzle(Difficulty.EASY));
        int[] empty = firstEmptyCell();
        state.select(empty[0], empty[1]);
        state.enterDigit(TestBoards.SOLVED[empty[0]][empty[1]]);
        events.clear();

        String id = facade.saveGame(LocalDateTime.of(2026, 1, 4, 9, 0, 0));
        SavedGame saved = storage.loadGame(id);

        assertEquals("2026-01-04_09-00-00", id);
        assertArrayEquals(state.getUserEntries(), saved.getEntries());
        assertArrayEquals(state.getPuzzle().getStart().toValues(), saved.getPuzzle().getStart().toValues());
        assertTrue(events.isEmpty(), "saving doesn't change the game");
    }

    @Test
    void resumingAMissingSaveIsAStorageError() {
        assertThrows(StorageException.class, () -> facade.loadSave("2020-01-01_00-00-00"));
    }

    @Test
    void standardWiringLoadsThePrototypeFromStorage() {
        GameFacade standard = GameFacade.create(new GameState(), storage);
        assertArrayEquals(TestBoards.SOLVED, standard.createQuickPuzzle(Difficulty.EASY).getSolution().toValues());
    }

    private int[] firstEmptyCell() {
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                if (state.getValue(r, c) == 0) {
                    return new int[]{r, c};
                }
            }
        }
        throw new AssertionError("no empty cell");
    }
}
