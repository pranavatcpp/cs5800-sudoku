package sudoku.engine.hint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.OptionalInt;
import org.junit.jupiter.api.Test;
import sudoku.model.Board;
import sudoku.model.Cell;
import sudoku.model.TestBoards;

/** Each unit strategy answers only when its unit is missing exactly one digit. */
class HintStrategyTest {

    private static Board solvedWithEmpty(int[]... cells) {
        Board board = TestBoards.solved();
        for (int[] rc : cells) {
            board.getCell(rc[0], rc[1]).setValue(Cell.EMPTY);
        }
        return board;
    }

    @Test
    void rowStrategyFindsTheLastDigitInARow() {
        Board board = solvedWithEmpty(new int[]{2, 4});
        assertEquals(OptionalInt.of(4), new RowHintStrategy().findValue(board, 2, 4));
    }

    @Test
    void columnStrategyFindsTheLastDigitInAColumn() {
        Board board = solvedWithEmpty(new int[]{6, 7});
        assertEquals(OptionalInt.of(8), new ColumnHintStrategy().findValue(board, 6, 7));
    }

    @Test
    void boxStrategyFindsTheLastDigitInABox() {
        Board board = solvedWithEmpty(new int[]{4, 4});
        assertEquals(OptionalInt.of(5), new BoxHintStrategy().findValue(board, 4, 4));
    }

    @Test
    void strategiesGiveNothingWhenMoreThanOneDigitIsMissing() {
        // (0,0) and (0,1): row 0 misses two digits; same for their box.
        Board board = solvedWithEmpty(new int[]{0, 0}, new int[]{0, 1}, new int[]{1, 0});
        assertTrue(new RowHintStrategy().findValue(board, 0, 0).isEmpty());
        assertTrue(new ColumnHintStrategy().findValue(board, 0, 0).isEmpty());
        assertTrue(new BoxHintStrategy().findValue(board, 0, 0).isEmpty());
    }

    @Test
    void eachStrategyOnlyLooksAtItsOwnUnit() {
        // Row 3 misses one digit, but column 0 and box 3 miss two.
        Board board = solvedWithEmpty(new int[]{3, 0}, new int[]{5, 0}, new int[]{4, 1});
        assertEquals(OptionalInt.of(8), new RowHintStrategy().findValue(board, 3, 0));
        assertTrue(new ColumnHintStrategy().findValue(board, 3, 0).isEmpty());
        assertTrue(new BoxHintStrategy().findValue(board, 3, 0).isEmpty());
    }

    @Test
    void namesAreRowColumnAndBox() {
        assertEquals("row", new RowHintStrategy().name());
        assertEquals("column", new ColumnHintStrategy().name());
        assertEquals("box", new BoxHintStrategy().name());
    }
}
