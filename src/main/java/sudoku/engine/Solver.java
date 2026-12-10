package sudoku.engine;

import sudoku.model.Board;

/**
 * Counts the solutions of a puzzle by backtracking.
 *
 * <p>Used to guarantee that every puzzle has exactly one solution
 * (requirement 1): call {@code countSolutions(board, 2)} and check the
 * result is 1. Stopping at the limit keeps this fast, because the search
 * never has to find every solution.
 *
 * <p>The search always fills the empty cell with the fewest possible digits
 * first, which cuts the search down sharply on real puzzles.
 */
public final class Solver {

    /** Bits 1–9 set: every digit possible. */
    private static final int ALL_DIGITS = 0b11_1111_1110;

    /**
     * Counts solutions of {@code board}, stopping as soon as {@code limit} are found.
     * The board itself is never changed.
     *
     * @param limit stop counting once this many solutions are found; at least 1
     * @return the number of solutions found, between 0 and {@code limit}.
     *         0 if the board already breaks a rule or can't be completed.
     */
    public int countSolutions(Board board, int limit) {
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be at least 1, was " + limit);
        }
        Grid grid = Grid.of(board.toValues());
        if (grid == null) {
            return 0; // the givens already break a rule
        }
        return search(grid, limit);
    }

    private static int search(Grid grid, int limit) {
        // Pick the empty cell with the fewest candidate digits.
        int bestRow = -1;
        int bestCol = -1;
        int bestMask = 0;
        int bestCount = Integer.MAX_VALUE;
        for (int r = 0; r < Board.SIZE && bestCount > 1; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                if (grid.values[r][c] != 0) {
                    continue;
                }
                int mask = grid.candidates(r, c);
                int count = Integer.bitCount(mask);
                if (count == 0) {
                    return 0; // dead end: this cell can't take any digit
                }
                if (count < bestCount) {
                    bestRow = r;
                    bestCol = c;
                    bestMask = mask;
                    bestCount = count;
                    if (count == 1) {
                        break;
                    }
                }
            }
        }
        if (bestRow == -1) {
            return 1; // no empty cells left: one complete solution
        }

        int found = 0;
        for (int digit = 1; digit <= Board.SIZE; digit++) {
            if ((bestMask & (1 << digit)) == 0) {
                continue;
            }
            grid.place(bestRow, bestCol, digit);
            found += search(grid, limit - found);
            grid.remove(bestRow, bestCol, digit);
            if (found >= limit) {
                break;
            }
        }
        return found;
    }

    /**
     * A working copy of the board's values, plus a bitmask per row, column
     * and box of the digits already used there. Bit {@code d} set means digit
     * {@code d} is taken. Shared with {@link BoardGenerator}.
     */
    static final class Grid {
        final int[][] values;
        private final int[] rowUsed = new int[Board.SIZE];
        private final int[] colUsed = new int[Board.SIZE];
        private final int[] boxUsed = new int[Board.SIZE];

        private Grid(int[][] values) {
            this.values = values;
        }

        /** An empty 9×9 grid. */
        static Grid empty() {
            return new Grid(new int[Board.SIZE][Board.SIZE]);
        }

        /** A grid holding {@code values}, or null if they already break a rule. */
        static Grid of(int[][] values) {
            Grid grid = new Grid(values);
            for (int r = 0; r < Board.SIZE; r++) {
                for (int c = 0; c < Board.SIZE; c++) {
                    int d = values[r][c];
                    if (d == 0) {
                        continue;
                    }
                    if (!grid.canPlace(r, c, d)) {
                        return null;
                    }
                    values[r][c] = 0;
                    grid.place(r, c, d);
                }
            }
            return grid;
        }

        /** Bitmask of the digits that could go in (r, c) without breaking a rule. */
        int candidates(int r, int c) {
            return ALL_DIGITS & ~(rowUsed[r] | colUsed[c] | boxUsed[Board.boxIndexOf(r, c)]);
        }

        boolean canPlace(int r, int c, int digit) {
            return (candidates(r, c) & (1 << digit)) != 0;
        }

        void place(int r, int c, int digit) {
            int bit = 1 << digit;
            values[r][c] = digit;
            rowUsed[r] |= bit;
            colUsed[c] |= bit;
            boxUsed[Board.boxIndexOf(r, c)] |= bit;
        }

        void remove(int r, int c, int digit) {
            int bit = ~(1 << digit);
            values[r][c] = 0;
            rowUsed[r] &= bit;
            colUsed[c] &= bit;
            boxUsed[Board.boxIndexOf(r, c)] &= bit;
        }
    }
}
