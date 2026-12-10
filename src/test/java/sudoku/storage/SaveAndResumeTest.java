package sudoku.storage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sudoku.model.Board;
import sudoku.model.CellOrigin;
import sudoku.model.Difficulty;
import sudoku.model.Puzzle;
import sudoku.model.TestBoards;
import sudoku.state.GameState;

/**
 * A game saved from Game State and restored into a new Game State matches
 * what was saved. Game State only supplies and accepts the data; storage
 * writes and reads it (in the app, GameFacade connects the two).
 */
class SaveAndResumeTest {

    @TempDir
    Path dataDir;

    private static final LocalDateTime TIME = LocalDateTime.of(2026, 12, 9, 15, 42, 10);

    private static String save(GameStorage storage, GameState state) {
        return storage.saveGame(new SavedGame(TIME, state.getPuzzle(), state.getUserEntries(), state.getHints()));
    }

    private GameState playedGame() {
        GameState state = new GameState();
        state.load(new Puzzle(TestBoards.solved(), Board.fromGivens(TestBoards.UNIQUE_PUZZLE), Difficulty.HARD));
        state.select(0, 2);
        state.enterDigit(4);      // correct entry
        state.select(1, 1);
        state.enterDigit(2);      // wrong entry (solution is 7)
        state.select(0, 3);
        state.applyHint();        // (0,3) = 6, locked
        return state;
    }

    @Test
    void savedGameResumesWithGivensEntriesAndLockedHints() {
        GameStorage storage = new GameStorage(dataDir);
        GameState original = playedGame();
        String id = save(storage, original);

        GameState resumed = new GameState();
        SavedGame saved = storage.loadGame(id);
        resumed.restore(saved.getPuzzle(), saved.getEntries(), saved.getHints());

        assertArrayEquals(original.getBoard().toValues(), resumed.getBoard().toValues());
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                assertEquals(original.getOrigin(r, c), resumed.getOrigin(r, c), "origin at " + r + "," + c);
            }
        }
        assertEquals(CellOrigin.GIVEN, resumed.getOrigin(0, 0));
        assertEquals(CellOrigin.USER, resumed.getOrigin(1, 1));
        assertEquals(CellOrigin.HINT, resumed.getOrigin(0, 3));
        assertTrue(resumed.isLocked(0, 3));
        assertEquals(Difficulty.HARD, resumed.getPuzzle().getDifficulty());
    }

    @Test
    void resumedHintStaysLockedAndCanNotBeUndone() {
        GameStorage storage = new GameStorage(dataDir);
        String id = save(storage, playedGame());

        GameState resumed = new GameState();
        SavedGame saved = storage.loadGame(id);
        resumed.restore(saved.getPuzzle(), saved.getEntries(), saved.getHints());

        resumed.select(0, 3);
        assertFalse(resumed.enterDigit(1));
        assertFalse(resumed.undo(), "history starts empty after resuming");
        // A new move after resuming, then undo: the hint is still there.
        resumed.select(0, 5);
        resumed.enterDigit(8);
        resumed.undo();
        assertEquals(6, resumed.getValue(0, 3));
        assertTrue(resumed.isLocked(0, 3));
    }
}
