package sudoku.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PuzzleTest {

    private static Board startWithTwoEmpty() {
        int[][] values = TestBoards.solvedValues();
        values[0][0] = 0;
        values[4][4] = 0;
        return Board.fromGivens(values);
    }

    @Test
    void holdsSolutionStartAndDifficulty() {
        Puzzle puzzle = new Puzzle(TestBoards.solved(), startWithTwoEmpty(), Difficulty.EASY);
        assertEquals(0, puzzle.getSolution().emptyCount());
        assertEquals(2, puzzle.getStart().emptyCount());
        assertEquals(Difficulty.EASY, puzzle.getDifficulty());
    }

    @Test
    void gettersHandOutCopies() {
        Puzzle puzzle = new Puzzle(TestBoards.solved(), startWithTwoEmpty(), Difficulty.MEDIUM);

        puzzle.getStart().getCell(0, 0).setValue(5);
        puzzle.getSolution().getCell(1, 1).setValue(1);

        assertTrue(puzzle.getStart().getCell(0, 0).isEmpty());
        assertEquals(7, puzzle.getSolution().getCell(1, 1).getValue());
    }

    @Test
    void changingTheInputBoardsLaterDoesNotChangeThePuzzle() {
        Board solution = TestBoards.solved();
        Board start = startWithTwoEmpty();
        Puzzle puzzle = new Puzzle(solution, start, Difficulty.HARD);

        start.getCell(0, 0).setValue(5);
        solution.getCell(8, 8).setValue(1);

        assertTrue(puzzle.getStart().getCell(0, 0).isEmpty());
        assertEquals(9, puzzle.getSolution().getCell(8, 8).getValue());
    }

    @Test
    void solutionMustBeFull() {
        assertThrows(IllegalArgumentException.class,
                () -> new Puzzle(startWithTwoEmpty(), startWithTwoEmpty(), Difficulty.EASY));
    }

    @Test
    void startValuesMustMatchTheSolution() {
        int[][] values = TestBoards.solvedValues();
        values[0][0] = 0;
        values[0][1] = 9; // solution has 3 here
        Board wrongStart = Board.fromGivens(values);

        assertThrows(IllegalArgumentException.class,
                () -> new Puzzle(TestBoards.solved(), wrongStart, Difficulty.EASY));
    }

    @Test
    void nullsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Puzzle(null, startWithTwoEmpty(), Difficulty.EASY));
        assertThrows(IllegalArgumentException.class,
                () -> new Puzzle(TestBoards.solved(), null, Difficulty.EASY));
        assertThrows(IllegalArgumentException.class,
                () -> new Puzzle(TestBoards.solved(), startWithTwoEmpty(), null));
    }
}
