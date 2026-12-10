package sudoku.model;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Iterator pattern: walks the 9 cells of one 3×3 box, left to right, top to bottom.
 * Box 0 is top-left, box 4 is the centre, box 8 is bottom-right.
 */
final class BoxIterator implements Iterator<Cell> {

    private final Board board;
    private final int box;
    private final int firstRow;
    private final int firstCol;
    private int index;

    BoxIterator(Board board, int box) {
        this.board = board;
        this.box = box;
        this.firstRow = (box / Board.BOX_SIZE) * Board.BOX_SIZE;
        this.firstCol = (box % Board.BOX_SIZE) * Board.BOX_SIZE;
    }

    @Override
    public boolean hasNext() {
        return index < Board.SIZE;
    }

    @Override
    public Cell next() {
        if (!hasNext()) {
            throw new NoSuchElementException("box " + box + " has only 9 cells");
        }
        int row = firstRow + index / Board.BOX_SIZE;
        int col = firstCol + index % Board.BOX_SIZE;
        index++;
        return board.getCell(row, col);
    }
}
