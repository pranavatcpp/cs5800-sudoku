package sudoku.model;

/**
 * One square of the 9×9 board.
 *
 * <p>A value of {@link #EMPTY} (0) means the cell is empty. The cell itself
 * does not enforce locking: game rules (such as rejecting edits to locked
 * cells) live in the Game State, not in the model.
 */
public final class Cell implements Prototype<Cell> {

    /** The value stored in an empty cell. */
    public static final int EMPTY = 0;

    private final int row;
    private final int col;
    private int value;
    private CellOrigin origin;

    /**
     * @param row    0–8
     * @param col    0–8
     * @param value  0 (empty) or 1–9
     * @param origin where the value came from; never null
     */
    public Cell(int row, int col, int value, CellOrigin origin) {
        Board.checkIndex(row, "row");
        Board.checkIndex(col, "col");
        checkValue(value);
        if (origin == null) {
            throw new IllegalArgumentException("origin must not be null");
        }
        this.row = row;
        this.col = col;
        this.value = value;
        this.origin = origin;
    }

    public int getRow() {
        return row;
    }

    public int getCol() {
        return col;
    }

    public int getValue() {
        return value;
    }

    /** Sets the value: 0 to empty the cell, or 1–9. */
    public void setValue(int value) {
        checkValue(value);
        this.value = value;
    }

    public CellOrigin getOrigin() {
        return origin;
    }

    public void setOrigin(CellOrigin origin) {
        if (origin == null) {
            throw new IllegalArgumentException("origin must not be null");
        }
        this.origin = origin;
    }

    public boolean isEmpty() {
        return value == EMPTY;
    }

    /** True for givens and hinted cells, which the player can't change. */
    public boolean isLocked() {
        return origin.isLocked();
    }

    @Override
    public Cell copy() {
        return new Cell(row, col, value, origin);
    }

    @Override
    public String toString() {
        return "Cell[" + row + "," + col + "]=" + value + " (" + origin + ")";
    }

    private static void checkValue(int value) {
        if (value < EMPTY || value > Board.SIZE) {
            throw new IllegalArgumentException("value must be 0–9, was " + value);
        }
    }
}
