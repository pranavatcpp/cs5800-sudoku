package sudoku.engine.hint;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import sudoku.model.Board;
import sudoku.model.Cell;

/**
 * Strategy pattern context: holds the hint strategies and tries them in order.
 *
 * <p>A hint is only given for an empty, unlocked cell. The first strategy
 * whose answer matches the puzzle's unique solution wins, and later
 * strategies are not consulted, so a hint always comes from one strategy.
 * An answer that disagrees with the solution (possible when the player has
 * wrong entries elsewhere) is ignored. If no strategy finds the value, the
 * solution's value is used, so a hint on an empty cell always succeeds.
 */
public final class HintProvider {

    /** Source recorded when no strategy could find the value. */
    public static final String SOURCE_SOLUTION = "solution";

    private final List<HintStrategy> strategies;

    /** The default order: row, then column, then box. */
    public HintProvider() {
        this(List.of(new RowHintStrategy(), new ColumnHintStrategy(), new BoxHintStrategy()));
    }

    /** @param strategies tried in this order; copied */
    public HintProvider(List<HintStrategy> strategies) {
        if (strategies == null) {
            throw new IllegalArgumentException("strategies must not be null");
        }
        for (HintStrategy strategy : strategies) {
            if (strategy == null) {
                throw new IllegalArgumentException("strategies must not contain null");
            }
        }
        this.strategies = List.copyOf(strategies);
    }

    /**
     * A hint for the cell at ({@code row}, {@code col}).
     *
     * @param board    the current board
     * @param solution the puzzle's unique solution
     * @return the hint, or empty if the cell is not empty or is locked
     */
    public Optional<Hint> getHint(Board board, Board solution, int row, int col) {
        Cell cell = board.getCell(row, col);
        if (!cell.isEmpty() || cell.isLocked()) {
            return Optional.empty();
        }
        int answer = solution.getCell(row, col).getValue();
        for (HintStrategy strategy : strategies) {
            OptionalInt value = strategy.findValue(board, row, col);
            if (value.isPresent() && value.getAsInt() == answer) {
                return Optional.of(new Hint(row, col, answer, strategy.name()));
            }
        }
        return Optional.of(new Hint(row, col, answer, SOURCE_SOLUTION));
    }
}
