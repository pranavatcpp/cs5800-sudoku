package sudoku.acceptance;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Use case 5: undo or redo a move. Also required test cases #4 (undo goes
 * exactly to the previous snapshot) and #5 (a snapshot after every user move).
 */
class UndoRedoAcceptanceTest extends AcceptanceTestBase {

    @Test
    void undoReversesAMoveAndRedoReappliesIt() {
        startKnownGame();
        click(0, 2);
        press(KeyEvent.VK_4);
        assertTrue(game.undo());
        assertEquals(0, game.getValue(0, 2));
        assertTrue(game.redo());
        assertEquals(4, game.getValue(0, 2));
    }

    /** Required test cases #4 and #5. */
    @Test
    void everyMoveCanBeUndoneOneSnapshotAtATime() {
        startKnownGame();
        List<int[][]> boards = new ArrayList<>();
        int[][] moves = {{0, 2, KeyEvent.VK_4}, {0, 3, KeyEvent.VK_6}, {0, 2, KeyEvent.VK_9},
                {4, 4, KeyEvent.VK_5}, {4, 4, KeyEvent.VK_DELETE}};
        for (int[] m : moves) {
            boards.add(game.getBoard().toValues());
            click(m[0], m[1]);
            press(m[2]);
        }

        for (int i = boards.size() - 1; i >= 0; i--) {
            assertTrue(game.undo(), "one snapshot per move: undo " + i);
            assertArrayEquals(boards.get(i), game.getBoard().toValues(), "board before move " + i);
        }
        assertFalse(game.undo());
    }

    @Test
    void redoReappliesMovesInOrderAndANewMoveClearsRedo() {
        startKnownGame();
        click(0, 2);
        press(KeyEvent.VK_4);
        press(KeyEvent.VK_1);
        game.undo();
        game.undo();
        game.redo();
        assertEquals(4, game.getValue(0, 2));
        game.redo();
        assertEquals(1, game.getValue(0, 2));

        game.undo();
        press(KeyEvent.VK_7);
        assertFalse(game.redo(), "a new move clears redo");
    }
}
