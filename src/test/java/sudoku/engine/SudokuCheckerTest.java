package sudoku.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;
import sudoku.model.Board;
import sudoku.model.Cell;
import sudoku.model.TestBoards;

class SudokuCheckerTest {

    private final SudokuChecker checker = new SudokuChecker();

    private static Board emptyWith(int[]... placements) {
        Board board = new Board();
        for (int[] p : placements) {
            board.getCell(p[0], p[1]).setValue(p[2]);
        }
        return board;
    }

    // ---------- findConflicts (requirement 6) ----------

    @Test
    void validPartialBoardHasNoConflicts() {
        assertTrue(checker.findConflicts(Board.fromGivens(TestBoards.UNIQUE_PUZZLE)).isEmpty());
    }

    @Test
    void emptyBoardHasNoConflicts() {
        assertTrue(checker.findConflicts(new Board()).isEmpty());
    }

    @Test
    void duplicateInARowFlagsBothCells() {
        // Same row, far-apart columns, different boxes.
        Board board = emptyWith(new int[]{2, 0, 5}, new int[]{2, 8, 5});
        Set<Cell> conflicts = checker.findConflicts(board);
        assertEquals(Set.of(board.getCell(2, 0), board.getCell(2, 8)), conflicts);
    }

    @Test
    void duplicateInAColumnFlagsBothCells() {
        Board board = emptyWith(new int[]{0, 6, 3}, new int[]{8, 6, 3});
        assertEquals(Set.of(board.getCell(0, 6), board.getCell(8, 6)), checker.findConflicts(board));
    }

    @Test
    void duplicateInABoxOnlyFlagsBothCells() {
        // (3,3) and (5,5): different row, different column, same centre box.
        Board board = emptyWith(new int[]{3, 3, 7}, new int[]{5, 5, 7});
        assertEquals(Set.of(board.getCell(3, 3), board.getCell(5, 5)), checker.findConflicts(board));
    }

    @Test
    void cellCanConflictInRowColumnAndBoxAtOnce() {
        // (0,0) clashes with (0,8) in its row, (8,0) in its column, (1,1) in its box.
        Board board = emptyWith(
                new int[]{0, 0, 4},
                new int[]{0, 8, 4},
                new int[]{8, 0, 4},
                new int[]{1, 1, 4});
        Set<Cell> conflicts = checker.findConflicts(board);
        assertEquals(4, conflicts.size());
        assertTrue(conflicts.contains(board.getCell(0, 0)));
    }

    @Test
    void differentDigitsDoNotConflict() {
        Board board = emptyWith(new int[]{0, 0, 1}, new int[]{0, 1, 2}, new int[]{1, 0, 3});
        assertTrue(checker.findConflicts(board).isEmpty());
    }

    @Test
    void wrongButLegalDigitIsNotAConflict() {
        // 1 at (0,2) is wrong (the solution has 4), but it breaks no rule yet.
        Board board = Board.fromGivens(TestBoards.UNIQUE_PUZZLE);
        board.getCell(0, 2).setValue(1);
        assertTrue(checker.findConflicts(board).isEmpty());
    }

    // ---------- isSolved (requirement 2) ----------

    @Test
    void solvedBoardIsSolved() {
        assertTrue(checker.isSolved(TestBoards.solved()));
    }

    @Test
    void fullBoardWithADuplicateIsNotSolved() {
        Board board = TestBoards.solved();
        board.getCell(0, 0).setValue(3); // row 0 now has two 3s
        assertEquals(0, board.emptyCount());
        assertFalse(checker.isSolved(board));
    }

    @Test
    void boardWithOneEmptyCellIsNotSolved() {
        Board board = TestBoards.solved();
        board.getCell(4, 4).setValue(Cell.EMPTY);
        assertFalse(checker.isSolved(board));
    }

    @Test
    void emptyBoardIsNotSolved() {
        assertFalse(checker.isSolved(new Board()));
    }
}
