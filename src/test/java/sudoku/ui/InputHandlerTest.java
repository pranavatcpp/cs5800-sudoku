package sudoku.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.KeyEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sudoku.model.Board;
import sudoku.model.Difficulty;
import sudoku.model.Puzzle;
import sudoku.model.TestBoards;
import sudoku.state.GameState;

class InputHandlerTest {

    private GameState state;
    private InputHandler input;

    @BeforeEach
    void setUp() {
        state = new GameState();
        state.load(new Puzzle(TestBoards.solved(), Board.fromGivens(TestBoards.UNIQUE_PUZZLE), Difficulty.EASY));
        input = new InputHandler(state);
        input.handleCellClick(0, 2); // empty cell
    }

    @Test
    void topRowAndNumberPadDigitsEnterValues() {
        assertTrue(input.handleKeyCode(KeyEvent.VK_4));
        assertEquals(4, state.getValue(0, 2));
        assertTrue(input.handleKeyCode(KeyEvent.VK_NUMPAD7));
        assertEquals(7, state.getValue(0, 2));
    }

    @Test
    void everyDigitKeyMapsToItsDigit() {
        for (int d = 1; d <= 9; d++) {
            assertEquals(d, InputHandler.digitFor(KeyEvent.VK_0 + d));
            assertEquals(d, InputHandler.digitFor(KeyEvent.VK_NUMPAD0 + d));
        }
        assertEquals(0, InputHandler.digitFor(KeyEvent.VK_0));
        assertEquals(0, InputHandler.digitFor(KeyEvent.VK_NUMPAD0));
    }

    @Test
    void backspaceAndDeleteClear() {
        input.handleKeyCode(KeyEvent.VK_4);
        assertTrue(input.handleKeyCode(KeyEvent.VK_BACK_SPACE));
        assertEquals(0, state.getValue(0, 2));
        input.handleKeyCode(KeyEvent.VK_4);
        assertTrue(input.handleKeyCode(KeyEvent.VK_DELETE));
        assertEquals(0, state.getValue(0, 2));
    }

    @Test
    void otherKeysAreIgnored() {
        for (int key : new int[]{KeyEvent.VK_A, KeyEvent.VK_0, KeyEvent.VK_SPACE, KeyEvent.VK_ENTER,
                KeyEvent.VK_MINUS, KeyEvent.VK_NUMPAD0, KeyEvent.VK_F1}) {
            assertFalse(input.handleKeyCode(key), "key " + KeyEvent.getKeyText(key));
        }
        assertEquals(0, state.getValue(0, 2));
        assertFalse(state.canUndo());
    }

    @Test
    void arrowKeysMoveTheSelection() {
        input.handleKeyCode(KeyEvent.VK_DOWN);
        input.handleKeyCode(KeyEvent.VK_RIGHT);
        assertEquals(1, state.getSelectedRow());
        assertEquals(3, state.getSelectedCol());
        input.handleKeyCode(KeyEvent.VK_UP);
        input.handleKeyCode(KeyEvent.VK_LEFT);
        assertEquals(0, state.getSelectedRow());
        assertEquals(2, state.getSelectedCol());
    }

    @Test
    void clickOutsideTheGridIsIgnored() {
        input.handleCellClick(9, 0);
        input.handleCellClick(0, -1);
        assertEquals(0, state.getSelectedRow());
        assertEquals(2, state.getSelectedCol());
    }

    @Test
    void disabledInputIgnoresEverything() {
        input.setEnabled(false);
        assertFalse(input.handleKeyCode(KeyEvent.VK_4));
        input.handleCellClick(5, 5);
        assertEquals(0, state.getValue(0, 2));
        assertEquals(0, state.getSelectedRow());
    }
}
