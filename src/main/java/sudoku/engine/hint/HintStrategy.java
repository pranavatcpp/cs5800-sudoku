package sudoku.engine.hint;

import java.util.OptionalInt;
import sudoku.model.Board;

/**
 * Strategy pattern: one way of working out the value of an empty cell.
 * {@link HintProvider} tries the strategies in order without knowing how
 * each one works, so new strategies can be added without changing it.
 */
public interface HintStrategy {

    /**
     * Works out the value for the empty cell at ({@code row}, {@code col}).
     *
     * @return the single digit this strategy can deduce, or empty if it
     *         can't narrow the cell down to one digit
     */
    OptionalInt findValue(Board board, int row, int col);

    /** Short name recorded as the hint's source, such as "row". */
    String name();
}
