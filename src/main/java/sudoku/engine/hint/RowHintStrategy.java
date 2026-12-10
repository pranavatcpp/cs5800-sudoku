package sudoku.engine.hint;

import java.util.OptionalInt;
import sudoku.model.Board;

/** Strategy: the cell's value is the one digit missing from its row. */
public final class RowHintStrategy implements HintStrategy {

    @Override
    public OptionalInt findValue(Board board, int row, int col) {
        return MissingDigit.in(board.row(row));
    }

    @Override
    public String name() {
        return "row";
    }
}
