package sudoku.acceptance;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.KeyEvent;
import org.junit.jupiter.api.Test;
import sudoku.model.Difficulty;

/**
 * Requirement 7: starting a new game asks for confirmation only when there is
 * unfinished progress. The UI asks exactly when {@code hasUnfinishedProgress()} is true.
 */
class NewGameConfirmationAcceptanceTest extends AcceptanceTestBase {

    @Test
    void untouchedGameNeedsNoConfirmation() {
        startNewGame(Difficulty.EASY);
        assertFalse(game.hasUnfinishedProgress());
    }

    @Test
    void anEntryMeansConfirmationIsNeeded() {
        startKnownGame();
        click(0, 2);
        press(KeyEvent.VK_4);
        assertTrue(game.hasUnfinishedProgress());
    }

    @Test
    void aHintMeansConfirmationIsNeeded() {
        startKnownGame();
        click(0, 2);
        game.applyHint();
        assertTrue(game.hasUnfinishedProgress());
    }

    @Test
    void undoingEveryEntryMeansNoConfirmationIsNeeded() {
        startKnownGame();
        click(0, 2);
        press(KeyEvent.VK_4);
        game.undo();
        assertFalse(game.hasUnfinishedProgress());
    }

    @Test
    void aSolvedGameNeedsNoConfirmation() {
        startKnownGame();
        typeTheSolution();
        assertTrue(game.isSolved());
        assertFalse(game.hasUnfinishedProgress());
    }

    @Test
    void startingTheNewGameReplacesTheOldOne() {
        startKnownGame();
        click(0, 2);
        press(KeyEvent.VK_4);
        startNewGame(Difficulty.HARD); // the player confirmed
        assertFalse(game.hasUnfinishedProgress());
        assertFalse(game.canUndo());
    }
}
