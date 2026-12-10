package sudoku.engine.creation;

import java.util.Random;
import sudoku.engine.Solver;
import sudoku.model.Board;

/**
 * Quick game. Prototype pattern: instead of generating a full board, it
 * deep-copies a stored one. The Template Method's shared steps then remove
 * values from the copy, so the stored prototype is never changed.
 */
public final class PrototypePuzzleCreator extends PuzzleCreator {

    private final Board prototype;

    /**
     * @param prototype a full, valid board; copied, so later changes to the
     *                  argument don't affect this creator
     */
    public PrototypePuzzleCreator(Board prototype, Solver solver, Random rng) {
        super(solver, rng);
        if (prototype == null || prototype.emptyCount() != 0
                || solver.countSolutions(prototype, 1) != 1) {
            throw new IllegalArgumentException("prototype must be a full, valid board");
        }
        this.prototype = prototype.copy();
    }

    /** A random-seeded creator for real games. */
    public PrototypePuzzleCreator(Board prototype) {
        this(prototype, new Solver(), new Random());
    }

    @Override
    protected Board obtainCompleteGrid() {
        return prototype.copy();
    }
}
