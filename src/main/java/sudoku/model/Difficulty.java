package sudoku.model;

/**
 * Difficulty is the share of the 81 cells left empty.
 * Typical 9×9 puzzles are 55%–73% empty; Medium sits at the average.
 */
public enum Difficulty {

    EASY(0.55),
    MEDIUM(0.64),
    HARD(0.73);

    private static final int TOTAL_CELLS = Board.SIZE * Board.SIZE;

    private final double emptyShare;

    Difficulty(double emptyShare) {
        this.emptyShare = emptyShare;
    }

    /** Share of cells left empty, from 0 to 1. */
    public double getEmptyShare() {
        return emptyShare;
    }

    /** Number of empty cells in a puzzle of this difficulty: 45, 52, or 59. */
    public int emptyCells() {
        return (int) Math.round(TOTAL_CELLS * emptyShare);
    }
}
