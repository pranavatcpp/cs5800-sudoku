package sudoku.model;

/**
 * The 9×9 Sudoku grid.
 *
 * <p><b>Iterator pattern:</b> {@link #row(int)}, {@link #column(int)} and
 * {@link #box(int)} each return the 9 cells of one unit, so every part of the
 * app walks the board the same way:
 * <pre>{@code for (Cell c : board.row(i)) { ... }}</pre>
 *
 * <p><b>Prototype pattern:</b> {@link #copy()} returns a deep copy.
 */
public final class Board implements Prototype<Board> {

    /** Number of rows, columns, boxes, and digits. */
    public static final int SIZE = 9;

    /** Width and height of one box. */
    public static final int BOX_SIZE = 3;

    private final Cell[][] cells = new Cell[SIZE][SIZE];

    /** Creates an empty board: every cell is 0 and editable ({@link CellOrigin#USER}). */
    public Board() {
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                cells[r][c] = new Cell(r, c, Cell.EMPTY, CellOrigin.USER);
            }
        }
    }

    /**
     * Builds a board from a 9×9 array of values. Non-zero values become
     * {@link CellOrigin#GIVEN}; zeros become empty {@link CellOrigin#USER} cells.
     */
    public static Board fromGivens(int[][] values) {
        checkShape(values);
        Board board = new Board();
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                int v = values[r][c];
                Cell cell = board.cells[r][c];
                cell.setValue(v);
                cell.setOrigin(v == Cell.EMPTY ? CellOrigin.USER : CellOrigin.GIVEN);
            }
        }
        return board;
    }

    public Cell getCell(int row, int col) {
        checkIndex(row, "row");
        checkIndex(col, "col");
        return cells[row][col];
    }

    /** The 9 cells of row {@code i} (0–8), left to right. */
    public Iterable<Cell> row(int i) {
        checkIndex(i, "row");
        return () -> new RowIterator(this, i);
    }

    /** The 9 cells of column {@code i} (0–8), top to bottom. */
    public Iterable<Cell> column(int i) {
        checkIndex(i, "column");
        return () -> new ColumnIterator(this, i);
    }

    /**
     * The 9 cells of box {@code i} (0–8), read left to right, top to bottom.
     * Boxes are numbered the same way: 0 is top-left, 4 is the centre, 8 is bottom-right.
     */
    public Iterable<Cell> box(int i) {
        checkIndex(i, "box");
        return () -> new BoxIterator(this, i);
    }

    /** The box number (0–8) that contains the given cell. */
    public static int boxIndexOf(int row, int col) {
        checkIndex(row, "row");
        checkIndex(col, "col");
        return (row / BOX_SIZE) * BOX_SIZE + (col / BOX_SIZE);
    }

    /** Number of empty cells. */
    public int emptyCount() {
        int count = 0;
        for (Cell[] row : cells) {
            for (Cell cell : row) {
                if (cell.isEmpty()) {
                    count++;
                }
            }
        }
        return count;
    }

    /** The values as a new 9×9 array (0 for empty). */
    public int[][] toValues() {
        int[][] values = new int[SIZE][SIZE];
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                values[r][c] = cells[r][c].getValue();
            }
        }
        return values;
    }

    /** Deep copy: every cell is copied, so the two boards share nothing. */
    @Override
    public Board copy() {
        Board copy = new Board();
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                copy.cells[r][c] = cells[r][c].copy();
            }
        }
        return copy;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                int v = cells[r][c].getValue();
                sb.append(v == Cell.EMPTY ? '.' : (char) ('0' + v));
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    static void checkIndex(int index, String name) {
        if (index < 0 || index >= SIZE) {
            throw new IndexOutOfBoundsException(name + " must be 0–8, was " + index);
        }
    }

    private static void checkShape(int[][] values) {
        if (values == null || values.length != SIZE) {
            throw new IllegalArgumentException("values must be a 9×9 array");
        }
        for (int[] row : values) {
            if (row == null || row.length != SIZE) {
                throw new IllegalArgumentException("values must be a 9×9 array");
            }
        }
    }
}
