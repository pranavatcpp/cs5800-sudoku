package sudoku.model;

/**
 * An immutable, playable puzzle: the full solution, the starting board, and
 * the difficulty.
 *
 * <p>Both boards are copied on the way in and on the way out, so nothing
 * outside this class can change them.
 */
public final class Puzzle {

    private final Board solution;
    private final Board start;
    private final Difficulty difficulty;

    /**
     * @param solution   a full board: no empty cells
     * @param start      the starting board; every filled cell must match the solution
     * @param difficulty never null
     * @throws IllegalArgumentException if the boards don't fit together
     */
    public Puzzle(Board solution, Board start, Difficulty difficulty) {
        if (solution == null || start == null || difficulty == null) {
            throw new IllegalArgumentException("solution, start and difficulty must not be null");
        }
        if (solution.emptyCount() != 0) {
            throw new IllegalArgumentException("solution must have no empty cells");
        }
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                Cell cell = start.getCell(r, c);
                if (!cell.isEmpty() && cell.getValue() != solution.getCell(r, c).getValue()) {
                    throw new IllegalArgumentException(
                            "start value at (" + r + "," + c + ") does not match the solution");
                }
            }
        }
        this.solution = solution.copy();
        this.start = start.copy();
        this.difficulty = difficulty;
    }

    /** A copy of the full solution. */
    public Board getSolution() {
        return solution.copy();
    }

    /** A copy of the starting board. */
    public Board getStart() {
        return start.copy();
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }
}
