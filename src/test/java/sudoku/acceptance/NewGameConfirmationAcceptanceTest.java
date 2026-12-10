package sudoku.acceptance;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.KeyEvent;
import org.junit.jupiter.api.Test;
import sudoku.controller.GameController;
import sudoku.controller.ScriptedView;
import sudoku.model.Difficulty;

/**
 * Requirement 7: starting a new game asks for confirmation only when there is
 * unfinished progress. The controller asks exactly when {@code hasUnfinishedProgress()}
 * is true; the last tests drive the New Game workflow itself.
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

    private GameController controllerAnswering(ScriptedView view) {
        GameController controller = new GameController(facade, game, ScriptedView.IMMEDIATE);
        controller.setView(view);
        return controller;
    }

    @Test
    void newGameButtonAsksAndKeepsTheGameWhenThePlayerSaysNo() {
        startKnownGame();
        click(0, 2);
        press(KeyEvent.VK_4);
        ScriptedView view = new ScriptedView();
        view.discardAnswer = false;

        controllerAnswering(view).newGame(Difficulty.HARD);

        assertTrue(view.confirmCount == 1, "asked once");
        assertTrue(game.getValue(0, 2) == 4, "progress kept");
    }

    @Test
    void newGameButtonDoesNotAskWhenThereIsNoProgress() {
        startKnownGame();
        ScriptedView view = new ScriptedView();

        controllerAnswering(view).newGame(Difficulty.HARD);

        assertTrue(view.confirmCount == 0, "not asked");
        assertTrue(game.getPuzzle().getDifficulty() == Difficulty.HARD, "new game started");
    }
}
