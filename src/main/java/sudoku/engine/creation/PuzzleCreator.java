package sudoku.engine.creation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import sudoku.engine.Solver;
import sudoku.model.Board;
import sudoku.model.Cell;
import sudoku.model.CellOrigin;
import sudoku.model.Difficulty;
import sudoku.model.Puzzle;

/**
 * Template Method pattern: the fixed steps for turning a full board into a
 * playable puzzle. New games and quick games share these steps and differ
 * only in where the full board comes from.
 *
 * <ol>
 *   <li>{@link #obtainCompleteGrid()}: the one step subclasses supply.</li>
 *   <li>Remove values one at a time, keeping exactly one solution after
 *       every removal (requirement 1).</li>
 *   <li>Return the playable {@link Puzzle}.</li>
 * </ol>
 */
public abstract class PuzzleCreator {

    /** How many full attempts to make before giving up on a difficulty. */
    static final int MAX_ATTEMPTS = 200;

    private final Solver solver;
    private final Random rng;

    protected PuzzleCreator(Solver solver, Random rng) {
        if (solver == null || rng == null) {
            throw new IllegalArgumentException("solver and rng must not be null");
        }
        this.solver = solver;
        this.rng = rng;
    }

    /**
     * The template method. {@code final}, so the order of the steps, and the
     * single-solution guarantee, can't be changed or skipped by a subclass.
     *
     * @throws IllegalStateException if no puzzle with the difficulty's number
     *         of empty cells and a single solution was found
     */
    public final Puzzle create(Difficulty difficulty) {
        if (difficulty == null) {
            throw new IllegalArgumentException("difficulty must not be null");
        }
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            Board full = obtainCompleteGrid();
            checkComplete(full);
            Board start = removeValues(full, difficulty);
            if (start != null) {
                return new Puzzle(full, start, difficulty);
            }
        }
        throw new IllegalStateException("could not create a " + difficulty
                + " puzzle with a single solution after " + MAX_ATTEMPTS + " attempts");
    }

    /** Step 1, supplied by each subclass: a full, valid board. */
    protected abstract Board obtainCompleteGrid();

    /**
     * Step 2: removes values from a copy of {@code full} in a random order.
     * After each removal the puzzle must still have exactly one solution;
     * if not, the value is put back. Stops once the difficulty's number of
     * empty cells is reached.
     *
     * @return the starting board, or null if this order couldn't reach the target
     */
    private Board removeValues(Board full, Difficulty difficulty) {
        int target = difficulty.emptyCells();
        Board start = full.copy();
        int removed = 0;
        for (int position : shuffledPositions()) {
            if (removed == target) {
                break;
            }
            Cell cell = start.getCell(position / Board.SIZE, position % Board.SIZE);
            int value = cell.getValue();
            cell.setValue(Cell.EMPTY);
            cell.setOrigin(CellOrigin.USER);
            if (solver.countSolutions(start, 2) == 1) {
                removed++;
            } else {
                cell.setValue(value);
                cell.setOrigin(CellOrigin.GIVEN);
            }
        }
        return removed == target ? start : null;
    }

    private List<Integer> shuffledPositions() {
        List<Integer> positions = new ArrayList<>(Board.SIZE * Board.SIZE);
        for (int i = 0; i < Board.SIZE * Board.SIZE; i++) {
            positions.add(i);
        }
        Collections.shuffle(positions, rng);
        return positions;
    }

    private void checkComplete(Board full) {
        if (full == null || full.emptyCount() != 0 || solver.countSolutions(full, 1) != 1) {
            throw new IllegalStateException("obtainCompleteGrid() must return a full, valid board");
        }
    }
}
