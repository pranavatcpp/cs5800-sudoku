package sudoku.engine;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import sudoku.model.Board;
import sudoku.model.Cell;
import sudoku.model.TestBoards;

class SolverTest {

    private final Solver solver = new Solver();

    @Test
    void knownUniquePuzzleHasExactlyOneSolution() {
        Board puzzle = Board.fromGivens(TestBoards.UNIQUE_PUZZLE);
        assertEquals(1, solver.countSolutions(puzzle, 2));
    }

    @Test
    void solvedBoardHasExactlyOneSolution() {
        assertEquals(1, solver.countSolutions(TestBoards.solved(), 2));
    }

    @Test
    void nearlyEmptyBoardHasSeveralSolutions() {
        Board nearlyEmpty = new Board();
        nearlyEmpty.getCell(0, 0).setValue(1);
        assertEquals(2, solver.countSolutions(nearlyEmpty, 2));
    }

    @Test
    void emptyingAWholeBandBreaksUniqueness() {
        // Empty rows 0–2 of the unique puzzle. Any solution's rows 0 and 1 can
        // then be swapped and still be valid (same columns, same boxes), so
        // there are guaranteed to be at least two solutions.
        int[][] values = new int[9][];
        for (int r = 0; r < 9; r++) {
            values[r] = TestBoards.UNIQUE_PUZZLE[r].clone();
        }
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                values[r][c] = 0;
            }
        }
        assertEquals(2, solver.countSolutions(Board.fromGivens(values), 2));
    }

    @Test
    void countingStopsAtTheLimit() {
        assertEquals(5, solver.countSolutions(new Board(), 5));
        assertEquals(1, solver.countSolutions(new Board(), 1));
    }

    @Test
    void boardThatAlreadyBreaksARuleHasNoSolutions() {
        Board board = new Board();
        board.getCell(0, 0).setValue(5);
        board.getCell(0, 1).setValue(5);
        assertEquals(0, solver.countSolutions(board, 2));
    }

    @Test
    void boardThatCanNotBeCompletedHasNoSolutions() {
        // No rule is broken yet, but (0,8) can take no digit:
        // row 0 holds 1–8, and column 8 holds 9.
        Board board = new Board();
        for (int c = 0; c < 8; c++) {
            board.getCell(0, c).setValue(c + 1);
        }
        board.getCell(5, 8).setValue(9);
        assertEquals(0, solver.countSolutions(board, 2));
    }

    @Test
    void countingDoesNotChangeTheBoard() {
        Board puzzle = Board.fromGivens(TestBoards.UNIQUE_PUZZLE);
        solver.countSolutions(puzzle, 2);
        assertArrayEquals(TestBoards.UNIQUE_PUZZLE, puzzle.toValues());
        assertEquals(Cell.EMPTY, puzzle.getCell(0, 2).getValue());
    }

    @Test
    void limitMustBeAtLeastOne() {
        assertThrows(IllegalArgumentException.class, () -> solver.countSolutions(new Board(), 0));
    }

    @Test
    void uniquenessCheckIsFast() {
        Board puzzle = Board.fromGivens(TestBoards.UNIQUE_PUZZLE);
        assertTimeoutPreemptively(Duration.ofSeconds(1), () -> {
            for (int i = 0; i < 100; i++) {
                solver.countSolutions(puzzle, 2);
            }
        });
    }
}
