package sudoku.engine;

import java.util.Random;
import sudoku.model.Board;

/**
 * Creates a fully filled, valid 9×9 Sudoku board.
 *
 * <p>This class <b>only</b> builds complete boards. It never removes values
 * and knows nothing about difficulty: turning a full board into a playable
 * puzzle is the job of the puzzle creators.
 *
 * <p>It fills the cells one by one, trying the digits in a random order and
 * backing up when a cell has no legal digit left. The {@link Random} decides
 * the order, so the same seed always gives the same board, which makes tests
 * repeatable.
 */
public class BoardGenerator {

    private static final int CELLS = Board.SIZE * Board.SIZE;

    private final Random rng;

    /** A generator with a random seed: a different board every run. */
    public BoardGenerator() {
        this(new Random());
    }

    /** A generator driven by {@code rng}; the same seed gives the same boards. */
    public BoardGenerator(Random rng) {
        if (rng == null) {
            throw new IllegalArgumentException("rng must not be null");
        }
        this.rng = rng;
    }

    /**
     * Returns a new, completely filled, valid board. Every cell is marked
     * {@code GIVEN}, because the full board is the puzzle's solution.
     */
    public Board generate() {
        Solver.Grid grid = Solver.Grid.empty();
        if (!fill(grid, 0)) {
            // Can't happen: an empty grid can always be completed.
            throw new IllegalStateException("could not fill an empty board");
        }
        return Board.fromGivens(grid.values);
    }

    /** Fills cells from {@code position} (0–80, row by row) to the end. */
    private boolean fill(Solver.Grid grid, int position) {
        if (position == CELLS) {
            return true;
        }
        int r = position / Board.SIZE;
        int c = position % Board.SIZE;
        for (int digit : shuffledDigits()) {
            if (grid.canPlace(r, c, digit)) {
                grid.place(r, c, digit);
                if (fill(grid, position + 1)) {
                    return true;
                }
                grid.remove(r, c, digit);
            }
        }
        return false; // no digit fits here: back up and try something else earlier
    }

    /** The digits 1–9 in a random order (Fisher–Yates shuffle). */
    private int[] shuffledDigits() {
        int[] digits = {1, 2, 3, 4, 5, 6, 7, 8, 9};
        for (int i = digits.length - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            int tmp = digits[i];
            digits[i] = digits[j];
            digits[j] = tmp;
        }
        return digits;
    }
}
