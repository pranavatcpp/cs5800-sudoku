package sudoku.acceptance;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.KeyEvent;
import java.util.List;
import org.junit.jupiter.api.Test;
import sudoku.model.CellOrigin;
import sudoku.model.Difficulty;

/** Requirement 8 and use case 6: save the game and resume it later. */
class SaveResumeAcceptanceTest extends AcceptanceTestBase {

    @Test
    void resumedGameHasTheOriginalPuzzleAndTheEntries() {
        startKnownGame();
        click(0, 2);
        press(KeyEvent.VK_4);   // correct
        click(1, 1);
        press(KeyEvent.VK_2);   // wrong, but still saved
        int[][] board = game.getBoard().toValues();
        String id = facade.saveGame();

        // Later: the player starts something else, then resumes the save
        startNewGame(Difficulty.HARD);
        assertEquals(List.of(id), facade.listSaves());
        facade.resumeGame(facade.loadSave(id));

        assertArrayEquals(board, game.getBoard().toValues());
        assertEquals(CellOrigin.GIVEN, game.getOrigin(0, 0), "original puzzle preserved");
        assertTrue(game.isLocked(0, 0));
        assertEquals(CellOrigin.USER, game.getOrigin(0, 2), "entries preserved and editable");
        assertEquals(2, game.getValue(1, 1));
    }

    @Test
    void resumedEntriesCanStillBeChanged() {
        startKnownGame();
        click(0, 2);
        press(KeyEvent.VK_1);
        String id = facade.saveGame();
        facade.resumeGame(facade.loadSave(id));

        click(0, 2);
        press(KeyEvent.VK_4);
        assertEquals(4, game.getValue(0, 2));
    }

    @Test
    void eachSaveIsKeptSeparately() throws InterruptedException {
        startKnownGame();
        click(0, 2);
        press(KeyEvent.VK_4);
        String first = facade.saveGame();
        press(KeyEvent.VK_DELETE);
        String second = facade.saveGame();

        assertEquals(2, facade.listSaves().size());
        facade.resumeGame(facade.loadSave(first));
        assertEquals(4, game.getValue(0, 2));
        facade.resumeGame(facade.loadSave(second));
        assertEquals(0, game.getValue(0, 2));
        assertFalse(first.equals(second));
    }
}
