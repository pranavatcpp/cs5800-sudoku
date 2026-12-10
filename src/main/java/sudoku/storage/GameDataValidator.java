package sudoku.storage;

import java.util.HashSet;
import java.util.Set;
import sudoku.engine.SudokuChecker;
import sudoku.engine.hint.Hint;
import sudoku.model.Board;
import sudoku.model.Cell;

/**
 * Checks that stored data makes sense as Sudoku, before it is written and
 * after it is read. It knows nothing about JSON or files.
 *
 * <p>A hand-edited or damaged file is therefore caught when it is loaded,
 * with a {@link StorageException}, instead of failing later inside the game.
 */
final class GameDataValidator {

    private final SudokuChecker checker = new SudokuChecker();

    /** A completed grid: every cell filled, no duplicates in any row, column or box. */
    void requireSolvedGrid(Board board, String what) {
        if (board == null || !checker.isSolved(board)) {
            throw new StorageException(what + " must be a full, valid board");
        }
    }

    /**
     * A saved game whose parts fit together:
     * <ul>
     *   <li>the solution is a full, valid board (the puzzle already guarantees
     *       the givens match it)</li>
     *   <li>entries are 0–9 and only on cells that aren't givens</li>
     *   <li>each hint is on a cell that isn't a given or an entry, appears once,
     *       and matches the solution</li>
     * </ul>
     */
    void requireValidSave(SavedGame game, String what) {
        if (game == null) {
            throw new StorageException(what + " is missing");
        }
        Board solution = game.getPuzzle().getSolution();
        Board start = game.getPuzzle().getStart();
        int[][] entries = game.getEntries();

        requireSolvedGrid(solution, what + " solution");

        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                int v = entries[r][c];
                if (v < Cell.EMPTY || v > Board.SIZE) {
                    throw new StorageException(what + ": entry at " + at(r, c) + " is not 0–9");
                }
                if (v != Cell.EMPTY && !start.getCell(r, c).isEmpty()) {
                    throw new StorageException(what + ": entry on the given at " + at(r, c));
                }
            }
        }

        Set<Integer> hinted = new HashSet<>();
        for (Hint hint : game.getHints()) {
            int r = hint.row();
            int c = hint.col();
            if (!start.getCell(r, c).isEmpty()) {
                throw new StorageException(what + ": hint on the given at " + at(r, c));
            }
            if (entries[r][c] != Cell.EMPTY) {
                throw new StorageException(what + ": hint and entry both at " + at(r, c));
            }
            if (!hinted.add(r * Board.SIZE + c)) {
                throw new StorageException(what + ": two hints at " + at(r, c));
            }
            if (hint.value() != solution.getCell(r, c).getValue()) {
                throw new StorageException(what + ": hint at " + at(r, c) + " doesn't match the solution");
            }
        }
    }

    private static String at(int r, int c) {
        return "(" + r + "," + c + ")";
    }
}
