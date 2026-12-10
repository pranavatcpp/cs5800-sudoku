package sudoku.engine.hint;

import java.util.OptionalInt;
import sudoku.model.Board;
import sudoku.model.Cell;

/** Shared helper for the unit strategies: the one digit missing from a unit. */
final class MissingDigit {

    private MissingDigit() {
    }

    /**
     * The digit 1–9 that doesn't appear in {@code unit}, if exactly one is missing.
     * If more than one digit is missing, the unit can't decide the cell on its own.
     */
    static OptionalInt in(Iterable<Cell> unit) {
        boolean[] present = new boolean[Board.SIZE + 1];
        for (Cell cell : unit) {
            if (!cell.isEmpty()) {
                present[cell.getValue()] = true;
            }
        }
        int missing = 0;
        int count = 0;
        for (int d = 1; d <= Board.SIZE; d++) {
            if (!present[d]) {
                missing = d;
                count++;
            }
        }
        return count == 1 ? OptionalInt.of(missing) : OptionalInt.empty();
    }
}
