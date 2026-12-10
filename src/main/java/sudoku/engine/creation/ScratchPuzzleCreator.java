package sudoku.engine.creation;

import java.util.Random;
import sudoku.engine.BoardGenerator;
import sudoku.engine.Solver;
import sudoku.model.Board;

/**
 * New game: fills in the Template Method's one variable step by asking the
 * {@link BoardGenerator} for a brand-new full board.
 */
public final class ScratchPuzzleCreator extends PuzzleCreator {

    private final BoardGenerator generator;

    public ScratchPuzzleCreator(BoardGenerator generator, Solver solver, Random rng) {
        super(solver, rng);
        if (generator == null) {
            throw new IllegalArgumentException("generator must not be null");
        }
        this.generator = generator;
    }

    /** A random-seeded creator for real games. */
    public ScratchPuzzleCreator() {
        this(new BoardGenerator(), new Solver(), new Random());
    }

    @Override
    protected Board obtainCompleteGrid() {
        return generator.generate();
    }
}
