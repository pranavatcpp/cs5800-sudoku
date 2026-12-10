package sudoku.state;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static sudoku.state.StateFixtures.enter;
import static sudoku.state.StateFixtures.loadedGame;
import static sudoku.state.StateFixtures.origins;
import static sudoku.state.StateFixtures.values;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import sudoku.engine.hint.Hint;
import sudoku.model.CellOrigin;
import sudoku.state.StateFixtures.RecordingObserver;

/**
 * Command + Memento undo/redo, and how hints interact with it.
 * Includes required test cases #3–#8.
 */
class UndoRedoAndHintTest {

    // ---------- Basic undo / redo ----------

    @Test
    void undoAndRedoTheFirstMove() {
        GameState state = loadedGame();
        enter(state, 0, 2, 4);

        assertTrue(state.undo());
        assertEquals(0, state.getValue(0, 2));
        assertFalse(state.canUndo());

        assertTrue(state.redo());
        assertEquals(4, state.getValue(0, 2));
        assertFalse(state.canRedo());
    }

    @Test
    void undoAndRedoWithNothingToDoReturnFalse() {
        GameState state = loadedGame();
        assertFalse(state.undo());
        assertFalse(state.redo());
    }

    @Test
    void newMoveClearsRedo() {
        GameState state = loadedGame();
        enter(state, 0, 2, 4);
        state.undo();
        assertTrue(state.canRedo());
        enter(state, 0, 3, 6);
        assertFalse(state.canRedo());
    }

    @Test
    void applyingAHintClearsRedo() {
        GameState state = loadedGame();
        enter(state, 0, 2, 4);
        state.undo();
        assertTrue(state.canRedo());
        state.select(0, 3);
        state.applyHint();
        assertFalse(state.canRedo());
    }

    @Test
    void mementoRestoresValuesAndOrigins() {
        GameState state = loadedGame();
        enter(state, 0, 2, 4);
        GameMemento snapshot = state.createMemento();
        int[][] valuesBefore = values(state);
        CellOrigin[][] originsBefore = origins(state);

        enter(state, 0, 3, 1);
        enter(state, 0, 2, 9);
        state.restoreMemento(snapshot);

        assertArrayEquals(valuesBefore, values(state));
        assertArrayEquals(originsBefore, origins(state));
    }

    @Test
    void redoOntoACellThatWasLaterHintedChangesNothing() {
        // Enter at (0,2), undo it, hint the same cell: redo is cleared by the hint.
        // Then make moves and undo back past the hint: the old move must not break the hint.
        GameState state = loadedGame();
        enter(state, 0, 2, 1);
        enter(state, 0, 2, 2);
        state.clearCell(); // (0,2) empty again
        state.applyHint(); // hint (0,2) = 4
        state.undo();      // undo the clear
        state.undo();      // undo the 2
        state.redo();      // redo "set 2" onto the hinted cell
        assertEquals(4, state.getValue(0, 2));
        assertEquals(CellOrigin.HINT, state.getOrigin(0, 2));
    }

    // ---------- Hint target ----------

    @Test
    void hintOnlyAppliesToTheSelectedEmptyCell() {
        GameState state = loadedGame();
        assertTrue(state.applyHint().isEmpty(), "nothing selected");

        state.select(0, 0); // given
        assertTrue(state.applyHint().isEmpty());

        enter(state, 0, 2, 1); // user-filled
        assertTrue(state.applyHint().isEmpty());

        state.select(0, 3); // empty
        Optional<Hint> hint = state.applyHint();
        assertTrue(hint.isPresent());
        assertEquals(6, state.getValue(0, 3));
        assertEquals(CellOrigin.HINT, state.getOrigin(0, 3));
        assertEquals(List.of(hint.get()), state.getHints());
    }

    // ---------- Required test case #3 ----------

    /** Required test case #3: hints can't be undone. */
    @Test
    void hintCanNotBeUndone() {
        GameState state = loadedGame();
        state.select(0, 2);
        state.applyHint();

        assertFalse(state.canUndo(), "a hint never goes on the undo stack");
        assertFalse(state.undo());
        assertEquals(4, state.getValue(0, 2));
        assertTrue(state.isLocked(0, 2));
    }

    // ---------- Required test case #6 ----------

    /** Required test case #6: undo doesn't remove hints. */
    @Test
    void undoingMovesBeforeAndAfterAHintKeepsTheHint() {
        GameState state = loadedGame();
        enter(state, 0, 3, 6);
        enter(state, 0, 5, 8);
        state.select(0, 2);
        state.applyHint();          // (0,2) = 4, locked
        enter(state, 0, 6, 9);
        enter(state, 0, 7, 1);

        while (state.undo()) {
            assertEquals(4, state.getValue(0, 2), "hint must survive every undo");
            assertEquals(CellOrigin.HINT, state.getOrigin(0, 2));
        }
        assertEquals(0, state.getValue(0, 3), "moves before the hint were undone");
        assertEquals(0, state.getValue(0, 7), "moves after the hint were undone");
        assertEquals(4, state.getValue(0, 2));
        assertTrue(state.isLocked(0, 2));
    }

    // ---------- Required test case #4 ----------

    /** Required test case #4: undo goes back exactly to the previous snapshot. */
    @Test
    void eachUndoRestoresExactlyTheBoardBeforeThatMove() {
        GameState state = loadedGame();
        List<int[][]> valuesBefore = new ArrayList<>();
        List<CellOrigin[][]> originsBefore = new ArrayList<>();
        int[][] moves = {{0, 2, 4}, {0, 3, 6}, {0, 2, 9}, {4, 4, 5}, {8, 0, 3}};

        for (int[] m : moves) {
            valuesBefore.add(values(state));
            originsBefore.add(origins(state));
            enter(state, m[0], m[1], m[2]);
        }
        state.select(4, 4);
        valuesBefore.add(values(state));
        originsBefore.add(origins(state));
        state.clearCell();

        for (int i = valuesBefore.size() - 1; i >= 0; i--) {
            assertTrue(state.undo());
            assertArrayEquals(valuesBefore.get(i), values(state), "values after undo to step " + i);
            assertArrayEquals(originsBefore.get(i), origins(state), "origins after undo to step " + i);
        }
        assertFalse(state.canUndo());
    }

    // ---------- Required test case #5 ----------

    /** Required test case #5: a snapshot is kept after each user move. */
    @Test
    void everyUserMoveAddsExactlyOneHistoryEntry() {
        GameState state = loadedGame();
        enter(state, 0, 2, 4);
        assertEquals(1, state.undoCount());
        enter(state, 0, 3, 6);
        assertEquals(2, state.undoCount());
        state.clearCell();
        assertEquals(3, state.undoCount());
        enter(state, 0, 3, 7);
        assertEquals(4, state.undoCount());

        state.select(0, 5);
        state.applyHint();
        assertEquals(4, state.undoCount(), "a hint is not a move");
    }

    /** Required test case #5: stored snapshots don't change when later moves are made. */
    @Test
    void storedSnapshotsAreNotChangedByLaterMoves() {
        GameState state = loadedGame();
        enter(state, 0, 2, 4);
        GameMemento snapshot = state.createMemento();
        int[][] valuesAtSnapshot = values(state);

        enter(state, 0, 2, 9);
        enter(state, 0, 3, 6);
        state.select(0, 5);
        state.applyHint();

        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                assertEquals(valuesAtSnapshot[r][c], snapshot.value(r, c), "cell " + r + "," + c);
            }
        }
    }

    // ---------- Required test case #7 ----------

    /** Required test case #7: incorrect values are still stored, without alerting the user. */
    @Test
    void wrongDigitWithoutAConflictIsStoredSilently() {
        GameState state = loadedGame();
        RecordingObserver observer = new RecordingObserver();
        state.select(0, 2);
        state.addObserver(observer);

        assertTrue(state.enterDigit(1)); // solution is 4; 1 breaks no rule
        assertEquals(1, state.getValue(0, 2));
        assertEquals(0, state.getConflictCount());
        assertEquals(List.of("board"), observer.events, "no alert, only a redraw");
    }

    /** Required test case #7: a wrong digit that breaks a rule is stored and only highlighted. */
    @Test
    void wrongDigitWithAConflictIsStoredAndOnlyHighlighted() {
        GameState state = loadedGame();
        RecordingObserver observer = new RecordingObserver();
        state.select(0, 2);
        state.addObserver(observer);

        assertTrue(state.enterDigit(5)); // row 0 already has a 5
        assertEquals(5, state.getValue(0, 2));
        assertTrue(state.isConflict(0, 2));
        assertEquals(List.of("board"), observer.events, "no alert, only a redraw");
    }

    // ---------- Required test case #8 ----------

    /** Required test case #8: the user can change values they entered themselves. */
    @Test
    void userCanOverwriteAndClearTheirOwnEntries() {
        GameState state = loadedGame();
        assertTrue(enter(state, 0, 2, 5));
        assertTrue(state.enterDigit(7));
        assertEquals(7, state.getValue(0, 2));
        assertTrue(state.clearCell());
        assertEquals(0, state.getValue(0, 2));
        assertEquals(3, state.undoCount(), "each change is its own undoable move");

        state.undo();
        assertEquals(7, state.getValue(0, 2));
        state.undo();
        assertEquals(5, state.getValue(0, 2));
    }

    /** Required test case #8, the other side: givens and hints refuse the same changes. */
    @Test
    void givensAndHintsRefuseTheChangesUserEntriesAllow() {
        GameState state = loadedGame();
        state.select(0, 0); // given
        assertFalse(state.enterDigit(7));
        assertFalse(state.clearCell());

        state.select(0, 2);
        state.applyHint();
        assertFalse(state.enterDigit(7));
        assertFalse(state.clearCell());
    }
}
