package sudoku.acceptance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.KeyEvent;
import org.junit.jupiter.api.Test;
import sudoku.model.CellOrigin;
import sudoku.model.Difficulty;

/** Requirement 4: the original puzzle values can't be modified. */
class GivenCellsProtectedAcceptanceTest extends AcceptanceTestBase {

    @Test
    void typingOrDeletingOnAGivenChangesNothing() {
        startKnownGame();
        click(0, 0); // given 5
        press(KeyEvent.VK_9);
        press(KeyEvent.VK_DELETE);
        press(KeyEvent.VK_BACK_SPACE);
        assertEquals(5, game.getValue(0, 0));
        assertEquals(CellOrigin.GIVEN, game.getOrigin(0, 0));
    }

    @Test
    void everyGivenInAGeneratedPuzzleIsLocked() {
        startNewGame(Difficulty.MEDIUM);
        int[][] before = game.getBoard().toValues();
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                if (before[r][c] != 0) {
                    assertTrue(game.isLocked(r, c));
                    click(r, c);
                    press(KeyEvent.VK_DELETE);
                }
            }
        }
        assertEquals(java.util.Arrays.deepToString(before), java.util.Arrays.deepToString(game.getBoard().toValues()));
    }
}
