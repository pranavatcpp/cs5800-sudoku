package sudoku.acceptance;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.Test;
import sudoku.engine.Solver;
import sudoku.model.Difficulty;
import sudoku.model.TestBoards;

/** Use case 4: play a stored puzzle without waiting for generation. */
class QuickGameAcceptanceTest extends AcceptanceTestBase {

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void quickGameUsesTheStoredBoardAtTheChosenDifficulty(Difficulty difficulty) {
        startQuickGame(difficulty);
        assertArrayEquals(TestBoards.SOLVED, game.getPuzzle().getSolution().toValues());
        assertEquals(difficulty.emptyCells(), game.getBoard().emptyCount());
        assertEquals(1, new Solver().countSolutions(game.getBoard(), 2));
    }

    @Test
    void quickGameIsFast() {
        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> startQuickGame(Difficulty.HARD));
    }

    @Test
    void playingAQuickGameNeverChangesTheStoredBoard() {
        startQuickGame(Difficulty.EASY);
        typeTheSolution();
        startQuickGame(Difficulty.HARD);
        assertArrayEquals(TestBoards.SOLVED, storage.loadPrototypeGrid().toValues());
    }
}
