package sudoku.acceptance;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.KeyEvent;
import org.junit.jupiter.api.Test;
import sudoku.model.Difficulty;

/** Requirement 2: solved only when every cell holds 1–9 with no duplicates. */
class SolvedDetectionAcceptanceTest extends AcceptanceTestBase {

    @Test
    void typingTheFullSolutionSolvesThePuzzle() {
        startNewGame(Difficulty.EASY);
        typeTheSolution();
        assertTrue(game.isSolved());
    }

    @Test
    void oneEmptyCellMeansNotSolved() {
        startNewGame(Difficulty.EASY);
        typeTheSolution();
        // Clear the last player cell
        for (int r = 8; r >= 0; r--) {
            for (int c = 8; c >= 0; c--) {
                if (!game.isLocked(r, c)) {
                    click(r, c);
                    press(KeyEvent.VK_DELETE);
                    assertFalse(game.isSolved());
                    return;
                }
            }
        }
    }

    @Test
    void aFullBoardWithADuplicateIsNotSolved() {
        startKnownGame();
        typeTheSolution();
        // (0,2) is a player cell; 6 duplicates the 6 just typed at (0,3)
        click(0, 2);
        press(KeyEvent.VK_6);
        assertFalse(game.isSolved());
        assertTrue(game.getBoard().emptyCount() == 0);
    }
}
