package sudoku.storage;

import java.time.LocalDateTime;
import java.util.List;
import sudoku.engine.hint.Hint;
import sudoku.model.Board;
import sudoku.model.Puzzle;

/**
 * Everything needed to resume a game (requirement 8): when it was saved, the
 * original puzzle, the player's entries, and the hints used.
 *
 * <p>Hints are kept separate from the original puzzle, so after resuming the
 * original clues can still be told apart from hints. Immutable.
 */
public final class SavedGame {

    private final LocalDateTime savedAt;
    private final Puzzle puzzle;
    private final int[][] entries;
    private final List<Hint> hints;

    /**
     * @param entries 9×9 array of the player's entries, 0 where there is none; copied
     * @param hints   hints used before saving; copied
     */
    public SavedGame(LocalDateTime savedAt, Puzzle puzzle, int[][] entries, List<Hint> hints) {
        if (savedAt == null || puzzle == null || entries == null || hints == null) {
            throw new IllegalArgumentException("savedAt, puzzle, entries and hints must not be null");
        }
        this.savedAt = savedAt;
        this.puzzle = puzzle;
        this.entries = copy(entries);
        this.hints = List.copyOf(hints);
    }

    public LocalDateTime getSavedAt() {
        return savedAt;
    }

    public Puzzle getPuzzle() {
        return puzzle;
    }

    /** A copy of the player's entries. */
    public int[][] getEntries() {
        return copy(entries);
    }

    public List<Hint> getHints() {
        return hints;
    }

    private static int[][] copy(int[][] values) {
        if (values.length != Board.SIZE) {
            throw new IllegalArgumentException("entries must be a 9×9 array");
        }
        int[][] copy = new int[Board.SIZE][];
        for (int r = 0; r < Board.SIZE; r++) {
            if (values[r] == null || values[r].length != Board.SIZE) {
                throw new IllegalArgumentException("entries must be a 9×9 array");
            }
            copy[r] = values[r].clone();
        }
        return copy;
    }
}
