package sudoku.ui;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import sudoku.state.GameState;

/**
 * Turns keyboard and mouse input into Game State actions.
 *
 * <ul>
 *   <li>Digits 1–9 (top row or number pad) enter a value.</li>
 *   <li>Backspace and Delete clear the selected cell.</li>
 *   <li>Arrow keys move the selection; a click selects a cell (requirement 5).</li>
 *   <li>Every other key is ignored (requirement 3).</li>
 * </ul>
 *
 * <p>The decision logic is in {@link #handleKeyCode(int)} and
 * {@link #handleCellClick(int, int)}, which need no window, so they can be tested directly.
 */
public final class InputHandler implements KeyListener {

    private final GameState state;
    private boolean enabled = true;

    public InputHandler(GameState state) {
        if (state == null) {
            throw new IllegalArgumentException("state must not be null");
        }
        this.state = state;
    }

    /** Turned off while a puzzle is generating, so the board can't be edited mid-load. */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Handles one key.
     *
     * @param keyCode a {@link KeyEvent} key code, such as {@code KeyEvent.VK_5}
     * @return true if the key was used, false if it was ignored
     */
    public boolean handleKeyCode(int keyCode) {
        if (!enabled || !state.isLoaded()) {
            return false;
        }
        int digit = digitFor(keyCode);
        if (digit != 0) {
            state.enterDigit(digit);
            return true;
        }
        switch (keyCode) {
            case KeyEvent.VK_BACK_SPACE, KeyEvent.VK_DELETE -> state.clearCell();
            case KeyEvent.VK_UP -> state.moveSelection(-1, 0);
            case KeyEvent.VK_DOWN -> state.moveSelection(1, 0);
            case KeyEvent.VK_LEFT -> state.moveSelection(0, -1);
            case KeyEvent.VK_RIGHT -> state.moveSelection(0, 1);
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Selects the clicked cell. Clicks outside the grid (row/col outside 0–8) are ignored. */
    public void handleCellClick(int row, int col) {
        if (!enabled || !state.isLoaded() || row < 0 || row > 8 || col < 0 || col > 8) {
            return;
        }
        state.select(row, col);
    }

    /** 1–9 for the digit keys, 0 for anything else (0 itself is not a valid entry). */
    static int digitFor(int keyCode) {
        if (keyCode >= KeyEvent.VK_1 && keyCode <= KeyEvent.VK_9) {
            return keyCode - KeyEvent.VK_0;
        }
        if (keyCode >= KeyEvent.VK_NUMPAD1 && keyCode <= KeyEvent.VK_NUMPAD9) {
            return keyCode - KeyEvent.VK_NUMPAD0;
        }
        return 0;
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (handleKeyCode(e.getKeyCode())) {
            e.consume();
        }
    }

    @Override
    public void keyTyped(KeyEvent e) {
        // All handling happens in keyPressed; typed characters are ignored.
    }

    @Override
    public void keyReleased(KeyEvent e) {
        // Not used.
    }
}
