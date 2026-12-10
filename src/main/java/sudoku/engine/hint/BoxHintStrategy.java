package sudoku.engine.hint;

import java.util.OptionalInt;
import sudoku.model.Board;

/** Strategy: the cell's value is the one digit missing from its 3×3 box. */
public final class BoxHintStrategy implements HintStrategy {

    @Override
    public OptionalInt findValue(Board board, int row, int col) {
        return MissingDigit.in(board.box(Board.boxIndexOf(row, col)));
    }

    @Override
    public String name() {
        return "box";
    }
}
