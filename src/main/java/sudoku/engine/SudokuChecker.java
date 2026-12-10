package sudoku.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import sudoku.model.Board;
import sudoku.model.Cell;

/**
 * Applies the Sudoku rules to a board.
 *
 * <p>Uses the board's row, column and box iterators, so every rule check
 * walks the board the same way.
 */
public final class SudokuChecker {

    /**
     * Every filled cell whose digit appears more than once in its row, column
     * or 3×3 box (requirement 6). Empty cells are never conflicts.
     *
     * @return the conflicting cells of {@code board}, in no particular order; empty if none
     */
    public Set<Cell> findConflicts(Board board) {
        Set<Cell> conflicts = new LinkedHashSet<>();
        for (int i = 0; i < Board.SIZE; i++) {
            addDuplicates(board.row(i), conflicts);
            addDuplicates(board.column(i), conflicts);
            addDuplicates(board.box(i), conflicts);
        }
        return Collections.unmodifiableSet(conflicts);
    }

    /**
     * True only when every cell holds a digit 1–9 and no row, column or box
     * has a duplicate (requirement 2).
     */
    public boolean isSolved(Board board) {
        return board.emptyCount() == 0 && findConflicts(board).isEmpty();
    }

    /** Adds every cell of one unit whose digit also appears elsewhere in that unit. */
    private static void addDuplicates(Iterable<Cell> unit, Set<Cell> conflicts) {
        List<List<Cell>> cellsByDigit = new ArrayList<>(Board.SIZE + 1);
        for (int d = 0; d <= Board.SIZE; d++) {
            cellsByDigit.add(new ArrayList<>(2));
        }
        for (Cell cell : unit) {
            if (!cell.isEmpty()) {
                cellsByDigit.get(cell.getValue()).add(cell);
            }
        }
        for (int d = 1; d <= Board.SIZE; d++) {
            List<Cell> cells = cellsByDigit.get(d);
            if (cells.size() > 1) {
                conflicts.addAll(cells);
            }
        }
    }
}
