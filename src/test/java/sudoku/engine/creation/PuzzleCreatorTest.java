package sudoku.engine.creation;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import sudoku.engine.BoardGenerator;
import sudoku.engine.Solver;
import sudoku.model.Board;
import sudoku.model.Cell;
import sudoku.model.CellOrigin;
import sudoku.model.Difficulty;
import sudoku.model.Puzzle;
import sudoku.model.TestBoards;

class PuzzleCreatorTest {

    private final Solver solver = new Solver();

    /** A generator that always returns the same known board, to check Scratch uses it. */
    private static final class FixedBoardGenerator extends BoardGenerator {
        int calls;

        @Override
        public Board generate() {
            calls++;
            return TestBoards.solved();
        }
    }

    private static ScratchPuzzleCreator scratch(long seed) {
        return new ScratchPuzzleCreator(new BoardGenerator(new Random(seed)), new Solver(), new Random(seed));
    }

    private static PrototypePuzzleCreator prototype(long seed) {
        return new PrototypePuzzleCreator(TestBoards.solved(), new Solver(), new Random(seed));
    }

    // ---------- Required test case #1 ----------

    /** Required test case #1: only one valid solution remains after values are removed. */
    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void scratchPuzzleHasExactlyOneSolutionAfterValuesAreRemoved(Difficulty difficulty) {
        for (long seed = 0; seed < 5; seed++) {
            Puzzle puzzle = scratch(seed).create(difficulty);
            assertEquals(1, solver.countSolutions(puzzle.getStart(), 2), "seed " + seed);
        }
    }

    /** Required test case #1, for quick games. */
    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void prototypePuzzleHasExactlyOneSolutionAfterValuesAreRemoved(Difficulty difficulty) {
        for (long seed = 0; seed < 5; seed++) {
            Puzzle puzzle = prototype(seed).create(difficulty);
            assertEquals(1, solver.countSolutions(puzzle.getStart(), 2), "seed " + seed);
        }
    }

    // ---------- Template Method steps ----------

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void puzzleHasExactlyTheDifficultysNumberOfEmptyCells(Difficulty difficulty) {
        assertEquals(difficulty.emptyCells(), scratch(1).create(difficulty).getStart().emptyCount());
        assertEquals(difficulty.emptyCells(), prototype(1).create(difficulty).getStart().emptyCount());
    }

    @Test
    void everyRemainingValueMatchesTheFullBoardAndIsGiven() {
        Puzzle puzzle = scratch(3).create(Difficulty.MEDIUM);
        Board start = puzzle.getStart();
        Board solution = puzzle.getSolution();
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                Cell cell = start.getCell(r, c);
                if (cell.isEmpty()) {
                    assertEquals(CellOrigin.USER, cell.getOrigin());
                } else {
                    assertEquals(solution.getCell(r, c).getValue(), cell.getValue());
                    assertEquals(CellOrigin.GIVEN, cell.getOrigin());
                }
            }
        }
    }

    @Test
    void scratchCreatorGetsItsBoardFromTheGenerator() {
        FixedBoardGenerator generator = new FixedBoardGenerator();
        Puzzle puzzle = new ScratchPuzzleCreator(generator, solver, new Random(4)).create(Difficulty.EASY);
        assertTrue(generator.calls >= 1);
        assertArrayEquals(TestBoards.SOLVED, puzzle.getSolution().toValues());
    }

    @Test
    void prototypeCreatorDoesNotChangeTheStoredBoard() {
        Board stored = TestBoards.solved();
        PrototypePuzzleCreator creator = new PrototypePuzzleCreator(stored, solver, new Random(5));
        creator.create(Difficulty.HARD);
        creator.create(Difficulty.EASY);
        assertArrayEquals(TestBoards.SOLVED, stored.toValues());
        // The creator's own copy is unchanged too: its puzzles still solve to the original board.
        assertArrayEquals(TestBoards.SOLVED, creator.create(Difficulty.MEDIUM).getSolution().toValues());
    }

    @Test
    void prototypeCreatorIsNotAffectedByLaterChangesToTheArgument() {
        Board stored = TestBoards.solved();
        PrototypePuzzleCreator creator = new PrototypePuzzleCreator(stored, solver, new Random(6));
        stored.getCell(0, 0).setValue(Cell.EMPTY);
        assertArrayEquals(TestBoards.SOLVED, creator.create(Difficulty.EASY).getSolution().toValues());
    }

    @Test
    void prototypeMustBeAFullValidBoard() {
        Board notFull = TestBoards.solved();
        notFull.getCell(0, 0).setValue(Cell.EMPTY);
        assertThrows(IllegalArgumentException.class,
                () -> new PrototypePuzzleCreator(notFull, solver, new Random()));

        Board invalid = TestBoards.solved();
        invalid.getCell(0, 0).setValue(3); // duplicate 3 in row 0
        assertThrows(IllegalArgumentException.class,
                () -> new PrototypePuzzleCreator(invalid, solver, new Random()));
    }

    @Test
    void sameSeedGivesTheSamePuzzle() {
        Puzzle a = scratch(42).create(Difficulty.MEDIUM);
        Puzzle b = scratch(42).create(Difficulty.MEDIUM);
        assertArrayEquals(a.getStart().toValues(), b.getStart().toValues());
    }

    @Test
    void hardPuzzlesAreCreatedQuickly() {
        // Plan checkpoint: Hard in under about 2 seconds on average. 10 puzzles in 20 s.
        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
            for (long seed = 100; seed < 110; seed++) {
                scratch(seed).create(Difficulty.HARD);
            }
        });
    }
}
