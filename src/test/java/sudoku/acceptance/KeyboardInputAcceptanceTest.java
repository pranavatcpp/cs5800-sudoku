package sudoku.acceptance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.awt.event.KeyEvent;
import org.junit.jupiter.api.Test;

/** Requirement 3: digits 1–9 enter values, Backspace/Delete clear, other keys are ignored. */
class KeyboardInputAcceptanceTest extends AcceptanceTestBase {

    @Test
    void digitKeysEnterValues() {
        startKnownGame();
        click(0, 2);
        for (int d = 1; d <= 9; d++) {
            press(KeyEvent.VK_0 + d);
            assertEquals(d, game.getValue(0, 2));
        }
    }

    @Test
    void backspaceAndDeleteClearTheCell() {
        startKnownGame();
        click(0, 2);
        press(KeyEvent.VK_4);
        press(KeyEvent.VK_BACK_SPACE);
        assertEquals(0, game.getValue(0, 2));

        press(KeyEvent.VK_4);
        press(KeyEvent.VK_DELETE);
        assertEquals(0, game.getValue(0, 2));
    }

    @Test
    void invalidCharactersAreIgnored() {
        startKnownGame();
        click(0, 2);
        for (int key : new int[]{KeyEvent.VK_0, KeyEvent.VK_A, KeyEvent.VK_Z, KeyEvent.VK_SPACE,
                KeyEvent.VK_PERIOD, KeyEvent.VK_ENTER, KeyEvent.VK_SLASH}) {
            press(key);
        }
        assertEquals(0, game.getValue(0, 2));
        assertFalse(game.canUndo(), "ignored keys are not moves");
    }
}
