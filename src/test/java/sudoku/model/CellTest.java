package sudoku.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CellTest {

    @Test
    void givenAndHintCellsAreLockedUserCellsAreNot() {
        assertTrue(new Cell(0, 0, 5, CellOrigin.GIVEN).isLocked());
        assertTrue(new Cell(0, 0, 5, CellOrigin.HINT).isLocked());
        assertFalse(new Cell(0, 0, 5, CellOrigin.USER).isLocked());
        assertFalse(new Cell(0, 0, Cell.EMPTY, CellOrigin.USER).isLocked());
    }

    @Test
    void emptyMeansValueZero() {
        Cell cell = new Cell(1, 1, Cell.EMPTY, CellOrigin.USER);
        assertTrue(cell.isEmpty());
        cell.setValue(9);
        assertFalse(cell.isEmpty());
        cell.setValue(Cell.EMPTY);
        assertTrue(cell.isEmpty());
    }

    @Test
    void valuesOutsideZeroToNineAreRejected() {
        Cell cell = new Cell(0, 0, Cell.EMPTY, CellOrigin.USER);
        assertThrows(IllegalArgumentException.class, () -> cell.setValue(10));
        assertThrows(IllegalArgumentException.class, () -> cell.setValue(-1));
        assertThrows(IllegalArgumentException.class, () -> new Cell(0, 0, 10, CellOrigin.USER));
    }

    @Test
    void positionAndOriginAreValidated() {
        assertThrows(IndexOutOfBoundsException.class, () -> new Cell(9, 0, 1, CellOrigin.USER));
        assertThrows(IllegalArgumentException.class, () -> new Cell(0, 0, 1, null));
        Cell cell = new Cell(0, 0, 1, CellOrigin.USER);
        assertThrows(IllegalArgumentException.class, () -> cell.setOrigin(null));
    }

    @Test
    void copyIsIndependent() {
        Cell original = new Cell(3, 4, 6, CellOrigin.USER);
        Cell copy = original.copy();

        assertNotSame(original, copy);
        assertEquals(6, copy.getValue());
        assertEquals(3, copy.getRow());
        assertEquals(4, copy.getCol());

        copy.setValue(2);
        copy.setOrigin(CellOrigin.HINT);
        assertEquals(6, original.getValue());
        assertEquals(CellOrigin.USER, original.getOrigin());
    }
}
