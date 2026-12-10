package sudoku.storage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sudoku.engine.SudokuChecker;
import sudoku.engine.hint.Hint;
import sudoku.model.Board;
import sudoku.model.Cell;
import sudoku.model.Difficulty;
import sudoku.model.Puzzle;
import sudoku.model.TestBoards;

class GameStorageTest {

    @TempDir
    Path dataDir;

    private GameStorage storage() {
        return new GameStorage(dataDir);
    }

    static void writePrototype(Path dataDir, int[][] grid) throws IOException {
        StringBuilder json = new StringBuilder("{\"grid\":[");
        for (int r = 0; r < grid.length; r++) {
            json.append(java.util.Arrays.toString(grid[r]));
            if (r < grid.length - 1) {
                json.append(',');
            }
        }
        json.append("]}");
        Files.createDirectories(dataDir.resolve("grids"));
        Files.writeString(dataDir.resolve("grids/prototype.json"), json);
    }

    private static Puzzle puzzle() {
        return new Puzzle(TestBoards.solved(), Board.fromGivens(TestBoards.UNIQUE_PUZZLE), Difficulty.MEDIUM);
    }

    private static final LocalDateTime TIME = LocalDateTime.of(2026, 12, 9, 15, 42, 10);

    // ---------- Prototype grid ----------

    @Test
    void realPrototypeFileInTheRepoLoadsAndIsSolved() {
        Board prototype = new GameStorage(Path.of("data")).loadPrototypeGrid();
        assertTrue(new SudokuChecker().isSolved(prototype));
    }

    @Test
    void prototypeLoadsFromItsFile() throws IOException {
        writePrototype(dataDir, TestBoards.SOLVED);
        assertArrayEquals(TestBoards.SOLVED, storage().loadPrototypeGrid().toValues());
    }

    @Test
    void missingPrototypeIsAStorageError() {
        assertThrows(StorageException.class, () -> storage().loadPrototypeGrid());
    }

    @Test
    void invalidPrototypeIsAStorageError() throws IOException {
        int[][] broken = TestBoards.solvedValues();
        broken[0][0] = 3; // duplicate 3 in row 0
        writePrototype(dataDir, broken);
        assertThrows(StorageException.class, () -> storage().loadPrototypeGrid());

        Files.writeString(dataDir.resolve("grids/prototype.json"), "{ not json");
        assertThrows(StorageException.class, () -> storage().loadPrototypeGrid());

        Files.writeString(dataDir.resolve("grids/prototype.json"), "{\"grid\": [[1,2,3]]}");
        assertThrows(StorageException.class, () -> storage().loadPrototypeGrid());
    }

    // ---------- Generated grids ----------

    @Test
    void completedGridsAreAppended() {
        GameStorage storage = storage();
        storage.saveCompletedGrid(TestBoards.solved());
        storage.saveCompletedGrid(TestBoards.solved());
        List<Board> grids = storage.loadCompletedGrids();
        assertEquals(2, grids.size());
        assertArrayEquals(TestBoards.SOLVED, grids.get(1).toValues());
    }

    @Test
    void onlyFullValidBoardsCanBeStoredAsCompletedGrids() {
        Board notFull = TestBoards.solved();
        notFull.getCell(0, 0).setValue(Cell.EMPTY);
        assertThrows(StorageException.class, () -> storage().saveCompletedGrid(notFull));
    }

    @Test
    void noCompletedGridsYetMeansAnEmptyList() {
        assertTrue(storage().loadCompletedGrids().isEmpty());
    }

    // ---------- Saved games (requirement 8) ----------

    @Test
    void savingAndLoadingGivesBackTheSameGame() {
        int[][] entries = new int[9][9];
        entries[0][2] = 4;
        entries[1][1] = 2; // wrong entries are saved as they are
        List<Hint> hints = List.of(new Hint(0, 3, 6, "row"), new Hint(8, 0, 3, "solution"));
        GameStorage storage = storage();

        String id = storage.saveGame(new SavedGame(TIME, puzzle(), entries, hints));
        SavedGame loaded = storage.loadGame(id);

        assertEquals("2026-12-09_15-42-10", id);
        assertEquals(TIME, loaded.getSavedAt());
        assertEquals(Difficulty.MEDIUM, loaded.getPuzzle().getDifficulty());
        assertArrayEquals(TestBoards.UNIQUE_PUZZLE, loaded.getPuzzle().getStart().toValues());
        assertArrayEquals(TestBoards.SOLVED, loaded.getPuzzle().getSolution().toValues());
        assertArrayEquals(entries, loaded.getEntries());
        assertEquals(hints, loaded.getHints());
    }

    @Test
    void savesAreNamedByDateAndTimeAndListedNewestFirst() {
        GameStorage storage = storage();
        SavedGame older = new SavedGame(TIME, puzzle(), new int[9][9], List.of());
        SavedGame newer = new SavedGame(TIME.plusDays(1), puzzle(), new int[9][9], List.of());
        storage.saveGame(older);
        storage.saveGame(newer);

        assertEquals(List.of("2026-12-10_15-42-10", "2026-12-09_15-42-10"), storage.listSaves());
    }

    @Test
    void twoSavesInTheSameSecondGetDifferentIds() {
        GameStorage storage = storage();
        SavedGame game = new SavedGame(TIME, puzzle(), new int[9][9], List.of());
        String first = storage.saveGame(game);
        String second = storage.saveGame(game);
        assertEquals("2026-12-09_15-42-10", first);
        assertEquals("2026-12-09_15-42-10-2", second);
        assertEquals(List.of(second, first), storage.listSaves());
    }

    @Test
    void noSavesYetMeansAnEmptyList() {
        assertTrue(storage().listSaves().isEmpty());
    }

    @Test
    void loadingAMissingOrDamagedSaveIsAStorageError() throws IOException {
        GameStorage storage = storage();
        assertThrows(StorageException.class, () -> storage.loadGame("2026-01-01_00-00-00"));

        Files.createDirectories(dataDir.resolve("saves"));
        Files.writeString(dataDir.resolve("saves/2026-01-01_00-00-00.json"), "{\"difficulty\":\"EASY\"}");
        assertThrows(StorageException.class, () -> storage.loadGame("2026-01-01_00-00-00"));
    }

    @Test
    void aSaveThatBreaksTheRulesIsCaughtWhenLoadedAndRefusedWhenSaved() throws IOException {
        GameStorage storage = storage();
        String id = storage.saveGame(new SavedGame(TIME, puzzle(), new int[9][9], List.of()));
        Path file = dataDir.resolve("saves/" + id + ".json");
        // Hand-edit the file: a hint whose value doesn't match the solution
        String json = Files.readString(file).replace("\"hints\": []",
                "\"hints\": [{\"row\": 0, \"col\": 2, \"value\": 1, \"source\": \"row\"}]");
        Files.writeString(file, json);
        assertThrows(StorageException.class, () -> storage.loadGame(id));

        int[][] onGiven = new int[9][9];
        onGiven[0][0] = 5;
        assertThrows(StorageException.class,
                () -> storage.saveGame(new SavedGame(TIME, puzzle(), onGiven, List.of())));
    }

        @Test
    void idsThatAreNotDatesAreRejected() {
        assertThrows(StorageException.class, () -> storage().loadGame("../../secret"));
        assertThrows(StorageException.class, () -> storage().loadGame(null));
    }
}
