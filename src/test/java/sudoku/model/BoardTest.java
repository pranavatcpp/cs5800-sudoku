package sudoku.model;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BoardTest {

    @Test
    void newBoardIsEmptyAndEditable() {
        Board board = new Board();
        assertEquals(81, board.emptyCount());
        assertEquals(CellOrigin.USER, board.getCell(4, 4).getOrigin());
    }

    @Test
    void fromGivensMarksFilledCellsGivenAndZerosEmpty() {
        int[][] values = TestBoards.solvedValues();
        values[0][0] = 0;
        values[8][8] = 0;
        Board board = Board.fromGivens(values);

        assertEquals(2, board.emptyCount());
        assertEquals(CellOrigin.USER, board.getCell(0, 0).getOrigin());
        assertTrue(board.getCell(0, 0).isEmpty());
        assertEquals(CellOrigin.GIVEN, board.getCell(0, 1).getOrigin());
        assertEquals(3, board.getCell(0, 1).getValue());
    }

    @Test
    void fromGivensRejectsWrongShape() {
        assertThrows(IllegalArgumentException.class, () -> Board.fromGivens(new int[8][9]));
        assertThrows(IllegalArgumentException.class, () -> Board.fromGivens(new int[9][8]));
        assertThrows(IllegalArgumentException.class, () -> Board.fromGivens(null));
    }

    @Test
    void toValuesReturnsAnIndependentArray() {
        Board board = TestBoards.solved();
        int[][] values = board.toValues();
        assertArrayEquals(TestBoards.SOLVED, values);

        values[0][0] = 9;
        assertEquals(5, board.getCell(0, 0).getValue());
    }

    /** Prototype pattern: the copy must be deep, or quick games would damage the stored board. */
    @Test
    void copyIsDeep() {
        Board original = TestBoards.solved();
        Board copy = original.copy();

        assertNotSame(original.getCell(0, 0), copy.getCell(0, 0));
        assertArrayEquals(original.toValues(), copy.toValues());

        copy.getCell(0, 0).setValue(Cell.EMPTY);
        copy.getCell(0, 0).setOrigin(CellOrigin.USER);
        copy.getCell(5, 5).setValue(1);

        assertEquals(5, original.getCell(0, 0).getValue());
        assertEquals(CellOrigin.GIVEN, original.getCell(0, 0).getOrigin());
        assertEquals(4, original.getCell(5, 5).getValue());
        assertEquals(0, original.emptyCount());
    }

    @Test
    void copyKeepsOriginsAndPositions() {
        Board original = new Board();
        original.getCell(2, 3).setValue(7);
        original.getCell(2, 3).setOrigin(CellOrigin.HINT);

        Cell copied = original.copy().getCell(2, 3);
        assertEquals(7, copied.getValue());
        assertEquals(CellOrigin.HINT, copied.getOrigin());
        assertEquals(2, copied.getRow());
        assertEquals(3, copied.getCol());
    }

    @Test
    void getCellRejectsOutOfRangeIndexes() {
        Board board = new Board();
        assertThrows(IndexOutOfBoundsException.class, () -> board.getCell(9, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> board.getCell(0, -1));
    }
}
