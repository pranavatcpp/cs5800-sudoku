package sudoku.model;

import java.util.Iterator;
import java.util.NoSuchElementException;

/** Iterator pattern: walks the 9 cells of one row, left to right. */
final class RowIterator implements Iterator<Cell> {

    private final Board board;
    private final int row;
    private int index;

    RowIterator(Board board, int row) {
        this.board = board;
        this.row = row;
    }

    @Override
    public boolean hasNext() {
        return index < Board.SIZE;
    }

    @Override
    public Cell next() {
        if (!hasNext()) {
            throw new NoSuchElementException("row " + row + " has only 9 cells");
        }
        return board.getCell(row, index++);
    }
}
