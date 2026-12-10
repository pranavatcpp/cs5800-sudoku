package sudoku.model;

import java.util.Iterator;
import java.util.NoSuchElementException;

/** Iterator pattern: walks the 9 cells of one column, top to bottom. */
final class ColumnIterator implements Iterator<Cell> {

    private final Board board;
    private final int col;
    private int index;

    ColumnIterator(Board board, int col) {
        this.board = board;
        this.col = col;
    }

    @Override
    public boolean hasNext() {
        return index < Board.SIZE;
    }

    @Override
    public Cell next() {
        if (!hasNext()) {
            throw new NoSuchElementException("column " + col + " has only 9 cells");
        }
        return board.getCell(index++, col);
    }
}
