package sudoku.engine.hint;

import java.util.OptionalInt;
import sudoku.model.Board;

/** Strategy: the cell's value is the one digit missing from its column. */
public final class ColumnHintStrategy implements HintStrategy {

    @Override
    public OptionalInt findValue(Board board, int row, int col) {
        return MissingDigit.in(board.column(col));
    }

    @Override
    public String name() {
        return "column";
    }
}
