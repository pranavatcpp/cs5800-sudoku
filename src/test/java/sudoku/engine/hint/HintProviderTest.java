package sudoku.engine.hint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;
import sudoku.model.Board;
import sudoku.model.Cell;
import sudoku.model.CellOrigin;
import sudoku.model.TestBoards;

class HintProviderTest {

    private final Board solution = TestBoards.solved();

    /** A strategy that always answers {@code answer} and records that it was asked. */
    private static final class SpyStrategy implements HintStrategy {
        private final String name;
        private final OptionalInt answer;
        private final List<String> calls;

        SpyStrategy(String name, OptionalInt answer, List<String> calls) {
            this.name = name;
            this.answer = answer;
            this.calls = calls;
        }

        @Override
        public OptionalInt findValue(Board board, int row, int col) {
            calls.add(name);
            return answer;
        }

        @Override
        public String name() {
            return name;
        }
    }

    private static Board solvedWithEmpty(int row, int col) {
        Board board = TestBoards.solved();
        board.getCell(row, col).setValue(Cell.EMPTY);
        board.getCell(row, col).setOrigin(CellOrigin.USER);
        return board;
    }

    // ---------- Required test case #2 ----------

    /** Required test case #2: a hint never comes from more than one strategy at once. */
    @Test
    void hintComesFromOnlyTheFirstStrategyThatSucceeds() {
        // With one empty cell, the row, column and box can ALL answer.
        Board board = solvedWithEmpty(4, 4);
        List<String> calls = new ArrayList<>();
        HintProvider provider = new HintProvider(List.of(
                new SpyStrategy("row", OptionalInt.of(5), calls),
                new SpyStrategy("column", OptionalInt.of(5), calls),
                new SpyStrategy("box", OptionalInt.of(5), calls)));

        Optional<Hint> hint = provider.getHint(board, solution, 4, 4);

        assertTrue(hint.isPresent());
        assertEquals("row", hint.get().source());
        assertEquals(List.of("row"), calls, "column and box must not be asked once row succeeds");
    }

    @Test
    void realStrategiesAlsoReturnASingleHintFromRow() {
        Board board = solvedWithEmpty(4, 4);
        Hint hint = new HintProvider().getHint(board, solution, 4, 4).orElseThrow();
        assertEquals(new Hint(4, 4, 5, "row"), hint);
    }

    // ---------- Order, solution check, fallback ----------

    @Test
    void strategiesAreTriedInOrderUntilOneSucceeds() {
        Board board = solvedWithEmpty(0, 0);
        List<String> calls = new ArrayList<>();
        HintProvider provider = new HintProvider(List.of(
                new SpyStrategy("row", OptionalInt.empty(), calls),
                new SpyStrategy("column", OptionalInt.empty(), calls),
                new SpyStrategy("box", OptionalInt.of(5), calls)));

        Hint hint = provider.getHint(board, solution, 0, 0).orElseThrow();
        assertEquals(List.of("row", "column", "box"), calls);
        assertEquals("box", hint.source());
    }

    @Test
    void answerThatDisagreesWithTheSolutionIsRejected() {
        // Row says 9, but the solution at (0,0) is 5; column agrees with the solution.
        Board board = solvedWithEmpty(0, 0);
        List<String> calls = new ArrayList<>();
        HintProvider provider = new HintProvider(List.of(
                new SpyStrategy("row", OptionalInt.of(9), calls),
                new SpyStrategy("column", OptionalInt.of(5), calls)));

        Hint hint = provider.getHint(board, solution, 0, 0).orElseThrow();
        assertEquals(5, hint.value());
        assertEquals("column", hint.source());
    }

    @Test
    void wrongUserEntryCanNotProduceAWrongHint() {
        // Row 0 has (0,0) empty and a wrong user entry at (0,1): 5 instead of 3.
        // The row then "misses" 3, which is wrong for (0,0); the solution says 5.
        Board board = solvedWithEmpty(0, 0);
        board.getCell(0, 1).setValue(5);
        board.getCell(0, 1).setOrigin(CellOrigin.USER);

        Hint hint = new HintProvider().getHint(board, solution, 0, 0).orElseThrow();
        assertEquals(5, hint.value());
    }

    @Test
    void fallsBackToTheSolutionWhenNoStrategyFindsTheValue() {
        Board board = Board.fromGivens(TestBoards.UNIQUE_PUZZLE); // many cells empty
        Hint hint = new HintProvider().getHint(board, solution, 0, 2).orElseThrow();
        assertEquals(4, hint.value());
        assertEquals(HintProvider.SOURCE_SOLUTION, hint.source());
    }

    @Test
    void hintValueAlwaysMatchesTheSolution() {
        Board board = Board.fromGivens(TestBoards.UNIQUE_PUZZLE);
        HintProvider provider = new HintProvider();
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                if (board.getCell(r, c).isEmpty()) {
                    assertEquals(TestBoards.SOLVED[r][c],
                            provider.getHint(board, solution, r, c).orElseThrow().value());
                }
            }
        }
    }

    // ---------- Only empty, unlocked cells ----------

    @Test
    void noHintForAGivenCell() {
        Board board = Board.fromGivens(TestBoards.UNIQUE_PUZZLE);
        assertTrue(new HintProvider().getHint(board, solution, 0, 0).isEmpty());
    }

    @Test
    void noHintForAHintedCell() {
        Board board = solvedWithEmpty(4, 4);
        board.getCell(4, 4).setValue(5);
        board.getCell(4, 4).setOrigin(CellOrigin.HINT);
        assertTrue(new HintProvider().getHint(board, solution, 4, 4).isEmpty());
    }

    @Test
    void noHintForACellTheUserFilled() {
        Board board = solvedWithEmpty(4, 4);
        board.getCell(4, 4).setValue(2);
        assertTrue(new HintProvider().getHint(board, solution, 4, 4).isEmpty());
    }
}
