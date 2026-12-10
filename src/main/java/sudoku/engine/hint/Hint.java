package sudoku.engine.hint;

/**
 * A hint for one cell: the value to place there, and where it came from.
 *
 * @param row    0–8
 * @param col    0–8
 * @param value  1–9, always the puzzle's solution value for this cell
 * @param source the strategy that found it ("row", "column", "box"),
 *               or {@link HintProvider#SOURCE_SOLUTION} for the fallback
 */
public record Hint(int row, int col, int value, String source) {

    public Hint {
        if (row < 0 || row > 8 || col < 0 || col > 8) {
            throw new IllegalArgumentException("row and col must be 0–8");
        }
        if (value < 1 || value > 9) {
            throw new IllegalArgumentException("value must be 1–9, was " + value);
        }
        if (source == null) {
            throw new IllegalArgumentException("source must not be null");
        }
    }
}
