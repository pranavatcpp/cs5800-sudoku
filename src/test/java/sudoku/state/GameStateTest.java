package sudoku.state;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static sudoku.state.StateFixtures.enter;
import static sudoku.state.StateFixtures.loadedGame;

import java.util.List;
import org.junit.jupiter.api.Test;
import sudoku.engine.hint.Hint;
import sudoku.model.CellOrigin;
import sudoku.model.TestBoards;
import sudoku.state.StateFixtures.RecordingObserver;

/** Loading, selection, entering values, locking, conflicts, solving, observers. */
class GameStateTest {

    // ---------- Loading ----------

    @Test
    void loadStartsWithTheStartingBoardAndNoSelection() {
        GameState state = loadedGame();
        assertArrayEquals(TestBoards.UNIQUE_PUZZLE, StateFixtures.values(state));
        assertFalse(state.hasSelection());
        assertFalse(state.canUndo());
        assertFalse(state.hasUnfinishedProgress());
    }

    @Test
    void queriesBeforeLoadingAreRejectedAndActionsIgnored() {
        GameState state = new GameState();
        assertFalse(state.isLoaded());
        assertThrows(IllegalStateException.class, state::getBoard);
        assertFalse(state.enterDigit(1));
        assertFalse(state.clearCell());
        assertTrue(state.applyHint().isEmpty());
        assertFalse(state.hasUnfinishedProgress());
    }

    @Test
    void loadingANewGameResetsEverything() {
        GameState state = loadedGame();
        enter(state, 0, 2, 4);
        state.load(StateFixtures.puzzle());
        assertArrayEquals(TestBoards.UNIQUE_PUZZLE, StateFixtures.values(state));
        assertFalse(state.canUndo());
        assertFalse(state.hasSelection());
    }

    // ---------- Selection (requirement 5) ----------

    @Test
    void selectAndArrowMovementStayOnTheBoard() {
        GameState state = loadedGame();
        state.moveSelection(0, 1); // nothing selected yet: goes to (0,0)
        assertEquals(0, state.getSelectedRow());
        assertEquals(0, state.getSelectedCol());

        state.moveSelection(-1, -1); // already at the top-left edge
        assertEquals(0, state.getSelectedRow());
        assertEquals(0, state.getSelectedCol());

        state.select(8, 7);
        state.moveSelection(1, 1);
        assertEquals(8, state.getSelectedRow());
        assertEquals(8, state.getSelectedCol());
    }

    @Test
    void selectingOutsideTheBoardIsRejected() {
        GameState state = loadedGame();
        assertThrows(IndexOutOfBoundsException.class, () -> state.select(9, 0));
    }

    // ---------- Entering values ----------

    @Test
    void digitGoesIntoTheSelectedCellAsAUserEntry() {
        GameState state = loadedGame();
        assertTrue(enter(state, 0, 2, 4));
        assertEquals(4, state.getValue(0, 2));
        assertEquals(CellOrigin.USER, state.getOrigin(0, 2));
    }

    @Test
    void invalidDigitsAndNoSelectionAreIgnored() {
        GameState state = loadedGame();
        assertFalse(state.enterDigit(5), "nothing selected");
        state.select(0, 2);
        assertFalse(state.enterDigit(0));
        assertFalse(state.enterDigit(10));
        assertFalse(state.enterDigit(-3));
        assertEquals(0, state.getValue(0, 2));
        assertFalse(state.canUndo());
    }

    @Test
    void enteringTheSameDigitAgainIsNotANewMove() {
        GameState state = loadedGame();
        enter(state, 0, 2, 4);
        assertFalse(state.enterDigit(4));
        assertEquals(1, state.undoCount());
    }

    @Test
    void clearingAnEmptyCellDoesNothing() {
        GameState state = loadedGame();
        state.select(0, 2);
        assertFalse(state.clearCell());
        assertFalse(state.canUndo());
    }

    // ---------- Locked cells (requirement 4) ----------

    @Test
    void givenCellCanNotBeChanged() {
        GameState state = loadedGame();
        state.select(0, 0); // given 5
        assertFalse(state.enterDigit(1));
        assertFalse(state.clearCell());
        assertEquals(5, state.getValue(0, 0));
        assertTrue(state.isLocked(0, 0));
        assertFalse(state.canUndo());
    }

    @Test
    void hintedCellCanNotBeChanged() {
        GameState state = loadedGame();
        state.select(0, 2);
        state.applyHint();
        assertFalse(state.enterDigit(1));
        assertFalse(state.clearCell());
        assertEquals(4, state.getValue(0, 2));
        assertTrue(state.isLocked(0, 2));
    }

    // ---------- Conflicts and solving (requirements 2 and 6) ----------

    @Test
    void conflictingEntryIsHighlightedAndClearingItRemovesTheConflict() {
        GameState state = loadedGame();
        enter(state, 0, 2, 5); // row 0 already has a given 5 at (0,0)
        assertTrue(state.isConflict(0, 2));
        assertTrue(state.isConflict(0, 0));
        state.clearCell();
        assertEquals(0, state.getConflictCount());
    }

    @Test
    void fillingInTheSolutionSolvesThePuzzleOnce() {
        GameState state = loadedGame();
        RecordingObserver observer = new RecordingObserver();
        state.addObserver(observer);

        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                if (!state.isLocked(r, c)) {
                    enter(state, r, c, TestBoards.SOLVED[r][c]);
                }
            }
        }

        assertTrue(state.isSolved());
        assertFalse(state.hasUnfinishedProgress());
        assertEquals(1, observer.events.stream().filter("solved"::equals).count());
    }

    @Test
    void fullBoardWithAMistakeIsNotSolved() {
        GameState state = loadedGame();
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                if (!state.isLocked(r, c)) {
                    enter(state, r, c, TestBoards.SOLVED[r][c]);
                }
            }
        }
        // Change one of the player's own digits: still full, now row 0 has two 6s.
        enter(state, 0, 2, 6);
        assertFalse(state.isSolved());
    }

    // ---------- Unfinished progress (requirement 7) ----------

    @Test
    void unfinishedProgressTracksEntriesAndHints() {
        GameState state = loadedGame();
        assertFalse(state.hasUnfinishedProgress());

        enter(state, 0, 2, 4);
        assertTrue(state.hasUnfinishedProgress());

        state.clearCell();
        assertFalse(state.hasUnfinishedProgress(), "no entries left");

        state.select(0, 3);
        state.applyHint();
        assertTrue(state.hasUnfinishedProgress(), "a hint counts as progress");
    }

    // ---------- Observers ----------

    @Test
    void observersReceiveEachKindOfEvent() {
        GameState state = new GameState();
        RecordingObserver observer = new RecordingObserver();
        state.addObserver(observer);

        state.load(StateFixtures.puzzle());
        state.select(0, 2);
        state.enterDigit(4);
        state.undo();
        state.redo();
        state.select(0, 3);
        state.applyHint();

        assertEquals(List.of("loaded", "selection", "board", "board", "board", "selection", "board"),
                observer.events);
    }

    @Test
    void removedObserverIsNoLongerNotified() {
        GameState state = loadedGame();
        RecordingObserver observer = new RecordingObserver();
        state.addObserver(observer);
        state.removeObserver(observer);
        enter(state, 0, 2, 4);
        assertTrue(observer.events.isEmpty());
    }

    // ---------- Restore (used by save/resume) ----------

    @Test
    void restoreBringsBackEntriesAndLockedHints() {
        int[][] entries = new int[9][9];
        entries[0][2] = 4;
        entries[1][1] = 2; // wrong, but entries are never checked
        List<Hint> hints = List.of(new Hint(0, 3, 6, "row"));

        GameState state = new GameState();
        state.restore(StateFixtures.puzzle(), entries, hints);

        assertEquals(4, state.getValue(0, 2));
        assertEquals(CellOrigin.USER, state.getOrigin(0, 2));
        assertEquals(2, state.getValue(1, 1));
        assertEquals(6, state.getValue(0, 3));
        assertEquals(CellOrigin.HINT, state.getOrigin(0, 3));
        assertTrue(state.isLocked(0, 3));
        assertEquals(hints, state.getHints());
        assertFalse(state.canUndo());
        assertArrayEquals(entries, state.getUserEntries());
    }

    @Test
    void restoreRejectsEntriesOnGivensAndBadHints() {
        GameState state = new GameState();
        int[][] onGiven = new int[9][9];
        onGiven[0][0] = 1;
        assertThrows(IllegalArgumentException.class,
                () -> state.restore(StateFixtures.puzzle(), onGiven, List.of()));

        assertThrows(IllegalArgumentException.class, () -> state.restore(StateFixtures.puzzle(),
                new int[9][9], List.of(new Hint(0, 2, 9, "row")))); // solution is 4

        assertThrows(IllegalArgumentException.class, () -> state.restore(StateFixtures.puzzle(),
                new int[9][9], List.of(new Hint(0, 0, 5, "row")))); // (0,0) is a given
    }
}
