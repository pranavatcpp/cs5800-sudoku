package sudoku.acceptance;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.event.KeyEvent;
import org.junit.jupiter.api.Test;

/** Requirement 5: cells can be selected by clicking or with the arrow keys. */
class SelectionAcceptanceTest extends AcceptanceTestBase {

    @Test
    void clickingSelectsACell() {
        startKnownGame();
        click(6, 3);
        assertEquals(6, game.getSelectedRow());
        assertEquals(3, game.getSelectedCol());
    }

    @Test
    void arrowKeysMoveTheSelectionAndStopAtTheEdges() {
        startKnownGame();
        click(0, 0);
        press(KeyEvent.VK_RIGHT);
        press(KeyEvent.VK_RIGHT);
        press(KeyEvent.VK_DOWN);
        assertEquals(1, game.getSelectedRow());
        assertEquals(2, game.getSelectedCol());

        for (int i = 0; i < 12; i++) {
            press(KeyEvent.VK_UP);
            press(KeyEvent.VK_LEFT);
        }
        assertEquals(0, game.getSelectedRow());
        assertEquals(0, game.getSelectedCol());
    }

    @Test
    void arrowKeyWithNothingSelectedStartsAtTheTopLeft() {
        startKnownGame();
        press(KeyEvent.VK_DOWN);
        assertEquals(0, game.getSelectedRow());
        assertEquals(0, game.getSelectedCol());
    }

    @Test
    void typedDigitGoesIntoTheCellChosenWithTheArrows() {
        startKnownGame();
        click(0, 0);
        press(KeyEvent.VK_RIGHT);
        press(KeyEvent.VK_RIGHT); // (0,2), empty
        press(KeyEvent.VK_4);
        assertEquals(4, game.getValue(0, 2));
    }
}
