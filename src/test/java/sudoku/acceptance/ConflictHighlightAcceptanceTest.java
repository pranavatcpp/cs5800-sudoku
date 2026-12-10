package sudoku.acceptance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.KeyEvent;
import org.junit.jupiter.api.Test;

/** Requirement 6: entries that break a Sudoku rule are highlighted. */
class ConflictHighlightAcceptanceTest extends AcceptanceTestBase {

    @Test
    void duplicateInARowHighlightsBothCells() {
        startKnownGame();
        click(0, 2);
        press(KeyEvent.VK_7); // row 0 has a given 7 at (0,4)
        assertTrue(game.isConflict(0, 2));
        assertTrue(game.isConflict(0, 4));
    }

    @Test
    void duplicateInAColumnIsHighlighted() {
        startKnownGame();
        click(1, 1);
        press(KeyEvent.VK_6); // column 1 has a given 6 at (6,1)
        assertTrue(game.isConflict(1, 1));
        assertTrue(game.isConflict(6, 1));
    }

    @Test
    void duplicateInABoxIsHighlighted() {
        startKnownGame();
        click(2, 0);
        press(KeyEvent.VK_3); // box 0 has a given 3 at (0,1); row 2 and column 0 have no 3
        assertTrue(game.isConflict(2, 0));
        assertTrue(game.isConflict(0, 1));
    }

    @Test
    void fixingTheEntryRemovesTheHighlight() {
        startKnownGame();
        click(0, 2);
        press(KeyEvent.VK_7);
        press(KeyEvent.VK_4);
        assertFalse(game.isConflict(0, 2));
        assertEquals(0, game.getConflictCount());
    }
}
