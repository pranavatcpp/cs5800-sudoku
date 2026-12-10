package sudoku.storage;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import sudoku.engine.hint.Hint;
import sudoku.model.Board;
import sudoku.model.Difficulty;
import sudoku.model.Puzzle;
import sudoku.model.TestBoards;

/** Whether stored data makes sense as Sudoku, with no JSON or files involved. */
class GameDataValidatorTest {

    private static final LocalDateTime TIME = LocalDateTime.of(2026, 3, 4, 5, 6, 7);
    private final GameDataValidator validator = new GameDataValidator();

    private static SavedGame save(int[][] entries, List<Hint> hints) {
        Puzzle puzzle = new Puzzle(TestBoards.solved(), Board.fromGivens(TestBoards.UNIQUE_PUZZLE), Difficulty.EASY);
        return new SavedGame(TIME, puzzle, entries, hints);
    }

    @Test
    void solvedGridPassesAndOthersFail() {
        assertDoesNotThrow(() -> validator.requireSolvedGrid(TestBoards.solved(), "grid"));
        assertThrows(StorageException.class,
                () -> validator.requireSolvedGrid(Board.fromGivens(TestBoards.UNIQUE_PUZZLE), "grid"));

        int[][] duplicate = TestBoards.solvedValues();
        duplicate[0][0] = duplicate[0][1];
        assertThrows(StorageException.class, () -> validator.requireSolvedGrid(Board.fromGivens(duplicate), "grid"));
        assertThrows(StorageException.class, () -> validator.requireSolvedGrid(null, "grid"));
    }

    @Test
    void consistentSavePasses() {
        int[][] entries = new int[9][9];
        entries[1][1] = 2; // wrong but allowed: wrong entries are saved as they are
        assertDoesNotThrow(() -> validator.requireValidSave(save(entries, List.of(new Hint(0, 2, 4, "row"))), "save"));
    }

    @Test
    void entryOnAGivenIsRejected() {
        int[][] entries = new int[9][9];
        entries[0][0] = 5; // (0,0) is a given
        assertThrows(StorageException.class, () -> validator.requireValidSave(save(entries, List.of()), "save"));
    }

    @Test
    void entryOutsideZeroToNineIsRejected() {
        int[][] entries = new int[9][9];
        entries[0][2] = 12;
        assertThrows(StorageException.class, () -> validator.requireValidSave(save(entries, List.of()), "save"));
    }

    @Test
    void badHintsAreRejected() {
        int[][] none = new int[9][9];
        assertThrows(StorageException.class,
                () -> validator.requireValidSave(save(none, List.of(new Hint(0, 0, 5, "row"))), "save"), "on a given");
        assertThrows(StorageException.class,
                () -> validator.requireValidSave(save(none, List.of(new Hint(0, 2, 1, "row"))), "save"), "wrong value");
        assertThrows(StorageException.class,
                () -> validator.requireValidSave(save(none,
                        List.of(new Hint(0, 2, 4, "row"), new Hint(0, 2, 4, "box"))), "save"), "twice");

        int[][] entries = new int[9][9];
        entries[0][2] = 4;
        assertThrows(StorageException.class,
                () -> validator.requireValidSave(save(entries, List.of(new Hint(0, 2, 4, "row"))), "save"),
                "on an entry");
    }
}
