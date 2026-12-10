package sudoku.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;

/** Iterator pattern: each unit iterator returns exactly the right 9 cells, in order. */
class BoardIteratorTest {

    private final Board board = TestBoards.solved();

    private static List<Cell> collect(Iterable<Cell> unit) {
        List<Cell> cells = new ArrayList<>();
        for (Cell c : unit) {
            cells.add(c);
        }
        return cells;
    }

    @Test
    void rowReturnsNineCellsLeftToRight() {
        List<Cell> cells = collect(board.row(3));
        assertEquals(9, cells.size());
        for (int i = 0; i < 9; i++) {
            assertEquals(3, cells.get(i).getRow());
            assertEquals(i, cells.get(i).getCol());
            assertEquals(TestBoards.SOLVED[3][i], cells.get(i).getValue());
        }
    }

    @Test
    void columnReturnsNineCellsTopToBottom() {
        List<Cell> cells = collect(board.column(7));
        assertEquals(9, cells.size());
        for (int i = 0; i < 9; i++) {
            assertEquals(i, cells.get(i).getRow());
            assertEquals(7, cells.get(i).getCol());
        }
    }

    @Test
    void centreBoxReturnsRowsAndColumnsThreeToFive() {
        List<Cell> cells = collect(board.box(4));
        assertEquals(9, cells.size());
        int i = 0;
        for (int r = 3; r <= 5; r++) {
            for (int c = 3; c <= 5; c++) {
                assertEquals(r, cells.get(i).getRow(), "row of cell " + i);
                assertEquals(c, cells.get(i).getCol(), "col of cell " + i);
                i++;
            }
        }
    }

    @Test
    void cornerBoxesCoverTheRightCells() {
        List<Cell> topLeft = collect(board.box(0));
        assertEquals(0, topLeft.get(0).getRow());
        assertEquals(0, topLeft.get(0).getCol());
        assertEquals(2, topLeft.get(8).getRow());
        assertEquals(2, topLeft.get(8).getCol());

        List<Cell> bottomRight = collect(board.box(8));
        assertEquals(6, bottomRight.get(0).getRow());
        assertEquals(6, bottomRight.get(0).getCol());
        assertEquals(8, bottomRight.get(8).getRow());
        assertEquals(8, bottomRight.get(8).getCol());
    }

    @Test
    void everyUnitOfASolvedBoardHoldsDigitsOneToNine() {
        for (int i = 0; i < 9; i++) {
            assertAllDigits(board.row(i));
            assertAllDigits(board.column(i));
            assertAllDigits(board.box(i));
        }
    }

    private static void assertAllDigits(Iterable<Cell> unit) {
        boolean[] seen = new boolean[10];
        for (Cell c : unit) {
            seen[c.getValue()] = true;
        }
        for (int d = 1; d <= 9; d++) {
            assertEquals(true, seen[d], "missing digit " + d);
        }
    }

    @Test
    void iteratorStopsAfterNineCells() {
        Iterator<Cell> it = board.box(2).iterator();
        for (int i = 0; i < 9; i++) {
            it.next();
        }
        assertFalse(it.hasNext());
        assertThrows(NoSuchElementException.class, it::next);
    }

    @Test
    void eachCallGivesAFreshIterator() {
        Iterable<Cell> row = board.row(0);
        assertEquals(9, collect(row).size());
        assertEquals(9, collect(row).size());
    }

    @Test
    void unitIndexOutsideZeroToEightIsRejected() {
        assertThrows(IndexOutOfBoundsException.class, () -> board.row(9));
        assertThrows(IndexOutOfBoundsException.class, () -> board.column(-1));
        assertThrows(IndexOutOfBoundsException.class, () -> board.box(9));
    }

    @Test
    void boxIndexOfMapsCellsToTheirBox() {
        assertEquals(0, Board.boxIndexOf(0, 0));
        assertEquals(4, Board.boxIndexOf(4, 4));
        assertEquals(5, Board.boxIndexOf(3, 8));
        assertEquals(8, Board.boxIndexOf(8, 8));
        assertEquals(6, Board.boxIndexOf(7, 1));
    }
}
