package sudoku.acceptance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import sudoku.engine.Solver;
import sudoku.engine.SudokuChecker;
import sudoku.model.Difficulty;

/**
 * Requirement 1, use case 1 (start a new game), use case 3 (choose difficulty),
 * and required test case #1 (only one valid solution after values are removed).
 */
class GeneratePuzzleAcceptanceTest extends AcceptanceTestBase {

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void newGameAtEachDifficultyHasTheRightEmptyCellsAndExactlyOneSolution(Difficulty difficulty) {
        // When the player picks a difficulty and starts a new game
        startNewGame(difficulty);

        // Then the board has that difficulty's number of empty cells
        assertEquals(difficulty.emptyCells(), game.getBoard().emptyCount());
        // And the puzzle has exactly one valid solution
        assertEquals(1, new Solver().countSolutions(game.getBoard(), 2));
        // And that solution is a valid, full Sudoku
        assertTrue(new SudokuChecker().isSolved(game.getPuzzle().getSolution()));
        // And the game starts clean
        assertEquals(0, game.getConflictCount());
        assertTrue(!game.canUndo() && !game.hasUnfinishedProgress());
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void harderDifficultiesLeaveMoreCellsEmpty(Difficulty difficulty) {
        startNewGame(difficulty);
        int empty = game.getBoard().emptyCount();
        assertTrue(empty >= 45 && empty <= 59, "between Easy (45) and Hard (59)");
    }
}
