package sudoku.acceptance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.KeyEvent;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import sudoku.engine.hint.Hint;
import sudoku.model.CellOrigin;
import sudoku.model.Difficulty;

/**
 * Use case 2: request a hint. Also required test cases #2 (one strategy per
 * hint), #3 (hints can't be undone) and #6 (undo doesn't remove hints).
 */
class HintAcceptanceTest extends AcceptanceTestBase {

    @Test
    void hintFillsTheSelectedEmptyCellWithTheSolutionAndLocksIt() {
        startNewGame(Difficulty.MEDIUM);
        int[] cell = firstEmptyCell();
        click(cell[0], cell[1]);

        Optional<Hint> hint = game.applyHint();

        int expected = game.getPuzzle().getSolution().getCell(cell[0], cell[1]).getValue();
        assertTrue(hint.isPresent());
        assertEquals(expected, game.getValue(cell[0], cell[1]));
        assertEquals(CellOrigin.HINT, game.getOrigin(cell[0], cell[1]));
        press(KeyEvent.VK_DELETE);
        assertEquals(expected, game.getValue(cell[0], cell[1]), "a hinted cell can't be edited");
    }

    /** Required test case #2. */
    @Test
    void hintComesFromExactlyOneStrategy() {
        startKnownGame();
        click(0, 2);
        Hint hint = game.applyHint().orElseThrow();
        assertTrue(java.util.Set.of("row", "column", "box", "solution").contains(hint.source()));
        assertEquals(1, game.getHints().size(), "one hint request, one hint");
    }

    @Test
    void noHintWithoutAnEmptySelectedCell() {
        startKnownGame();
        assertTrue(game.applyHint().isEmpty(), "nothing selected");
        click(0, 0);
        assertTrue(game.applyHint().isEmpty(), "given");
        click(0, 2);
        press(KeyEvent.VK_1);
        assertTrue(game.applyHint().isEmpty(), "player's own entry");
    }

    /** Required test case #3. */
    @Test
    void hintCanNotBeUndone() {
        startKnownGame();
        click(0, 2);
        game.applyHint();
        assertFalse(game.undo());
        assertEquals(4, game.getValue(0, 2));
    }

    /** Required test case #6. */
    @Test
    void undoingEveryMoveKeepsTheHint() {
        startKnownGame();
        click(0, 3);
        press(KeyEvent.VK_6);
        click(0, 2);
        game.applyHint();
        click(0, 5);
        press(KeyEvent.VK_8);

        while (game.undo()) {
            assertEquals(4, game.getValue(0, 2));
        }
        assertEquals(CellOrigin.HINT, game.getOrigin(0, 2));
        assertEquals(0, game.getValue(0, 3));
        assertEquals(0, game.getValue(0, 5));
    }

    @Test
    void hintSurvivesRedoAndSaveResume() {
        startKnownGame();
        click(0, 3);
        press(KeyEvent.VK_6);
        game.undo();
        click(0, 2);
        game.applyHint();
        assertFalse(game.redo(), "a hint clears redo");

        String id = facade.saveGame();
        startNewGame(Difficulty.EASY);
        facade.resumeGame(facade.loadSave(id));
        assertEquals(4, game.getValue(0, 2));
        assertTrue(game.isLocked(0, 2));
        assertFalse(game.undo());
        assertEquals(4, game.getValue(0, 2));
    }
}
