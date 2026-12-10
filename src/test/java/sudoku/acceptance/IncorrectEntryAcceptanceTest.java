package sudoku.acceptance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import sudoku.state.GameObserver;
import sudoku.state.GameState;

/**
 * Required test case #7: incorrect values are still stored without alerting
 * the player. Only rule conflicts are highlighted (requirement 6).
 */
class IncorrectEntryAcceptanceTest extends AcceptanceTestBase {

    private final List<String> events = new ArrayList<>();

    private void listen() {
        game.addObserver(new GameObserver() {
            @Override
            public void onBoardChanged(GameState s) {
                events.add("board");
            }

            @Override
            public void onGameSolved(GameState s) {
                events.add("solved");
            }

            @Override
            public void onGameLoaded(GameState s) {
                events.add("loaded");
            }
        });
    }

    @Test
    void wrongDigitThatBreaksNoRuleIsStoredWithNoHighlight() {
        startKnownGame();
        click(0, 2);
        listen();
        press(KeyEvent.VK_1); // solution is 4, but 1 breaks no rule
        assertEquals(1, game.getValue(0, 2));
        assertFalse(game.isConflict(0, 2));
        assertEquals(List.of("board"), events, "only a redraw, no alert");
    }

    @Test
    void wrongDigitThatBreaksARuleIsStoredAndOnlyHighlighted() {
        startKnownGame();
        click(0, 2);
        listen();
        press(KeyEvent.VK_5); // duplicates the given 5 in row 0
        assertEquals(5, game.getValue(0, 2));
        assertTrue(game.isConflict(0, 2));
        assertEquals(List.of("board"), events, "only a redraw, no alert");
    }
}
