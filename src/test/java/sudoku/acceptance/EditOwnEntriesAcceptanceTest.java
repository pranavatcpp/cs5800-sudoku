package sudoku.acceptance;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.event.KeyEvent;
import org.junit.jupiter.api.Test;
import sudoku.model.CellOrigin;

/**
 * Required test case #8: the player can change values they entered themselves,
 * but not givens or hints (requirement 4).
 */
class EditOwnEntriesAcceptanceTest extends AcceptanceTestBase {

    @Test
    void playerCanOverwriteAndClearTheirOwnDigit() {
        startKnownGame();
        click(0, 2);
        press(KeyEvent.VK_5);
        press(KeyEvent.VK_7);
        assertEquals(7, game.getValue(0, 2));
        assertEquals(CellOrigin.USER, game.getOrigin(0, 2));
        press(KeyEvent.VK_BACK_SPACE);
        assertEquals(0, game.getValue(0, 2));
    }

    @Test
    void givensAndHintsCanNotBeChangedTheSameWay() {
        startKnownGame();
        click(0, 0);           // given 5
        press(KeyEvent.VK_7);
        assertEquals(5, game.getValue(0, 0));

        click(0, 2);
        game.applyHint();      // hint 4
        press(KeyEvent.VK_7);
        press(KeyEvent.VK_BACK_SPACE);
        assertEquals(4, game.getValue(0, 2));
    }
}
