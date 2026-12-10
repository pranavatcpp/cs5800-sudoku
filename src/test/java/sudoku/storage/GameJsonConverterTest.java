package sudoku.storage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import sudoku.engine.hint.Hint;
import sudoku.model.Board;
import sudoku.model.CellOrigin;
import sudoku.model.Difficulty;
import sudoku.model.Puzzle;
import sudoku.model.TestBoards;

/** JSON text ⇄ objects, with no files involved. Only the form of the data is checked here. */
class GameJsonConverterTest {

    private final GameJsonConverter converter = new GameJsonConverter();

    private static Puzzle puzzle() {
        return new Puzzle(TestBoards.solved(), Board.fromGivens(TestBoards.UNIQUE_PUZZLE), Difficulty.HARD);
    }

    @Test
    void gridJsonBecomesABoardOfGivens() {
        Board board = converter.readGrid("{\"grid\":" + java.util.Arrays.deepToString(TestBoards.SOLVED) + "}", "grid");
        assertArrayEquals(TestBoards.SOLVED, board.toValues());
        assertEquals(CellOrigin.GIVEN, board.getCell(4, 4).getOrigin());
    }

    @Test
    void generatedGridsRoundTrip() {
        List<Board> boards = List.of(TestBoards.solved(), TestBoards.solved());
        List<Board> back = converter.readGrids(converter.writeGrids(boards), "grids");
        assertEquals(2, back.size());
        assertArrayEquals(TestBoards.SOLVED, back.get(1).toValues());
    }

    @Test
    void savedGameRoundTrips() {
        int[][] entries = new int[9][9];
        entries[1][1] = 2;
        List<Hint> hints = List.of(new Hint(0, 2, 4, "row"));
        SavedGame game = new SavedGame(LocalDateTime.of(2026, 3, 4, 5, 6, 7), puzzle(), entries, hints);

        SavedGame back = converter.readSave(converter.writeSave(game), "save");

        assertEquals(game.getSavedAt(), back.getSavedAt());
        assertEquals(Difficulty.HARD, back.getPuzzle().getDifficulty());
        assertArrayEquals(TestBoards.UNIQUE_PUZZLE, back.getPuzzle().getStart().toValues());
        assertArrayEquals(entries, back.getEntries());
        assertEquals(hints, back.getHints());
    }

    @Test
    void writtenSaveIsReadableJsonWithNamedFields() {
        String json = converter.writeSave(new SavedGame(LocalDateTime.of(2026, 3, 4, 5, 6, 7), puzzle(),
                new int[9][9], List.of()));
        for (String field : List.of("savedAt", "difficulty", "solution", "start", "entries", "hints")) {
            assertTrue(json.contains("\"" + field + "\""), field);
        }
    }

    @Test
    void badFormIsAStorageError() {
        assertThrows(StorageException.class, () -> converter.readGrid("not json {", "grid"));
        assertThrows(StorageException.class, () -> converter.readGrid("", "grid"));
        assertThrows(StorageException.class, () -> converter.readGrid("{}", "grid"));
        assertThrows(StorageException.class, () -> converter.readGrid("{\"grid\":[[1,2,3]]}", "grid"));
        assertThrows(StorageException.class, () -> converter.readSave("{\"difficulty\":\"EASY\"}", "save"));
    }

    @Test
    void unknownDifficultyOrDateIsAStorageError() {
        String good = converter.writeSave(new SavedGame(LocalDateTime.of(2026, 3, 4, 5, 6, 7), puzzle(),
                new int[9][9], List.of()));
        assertThrows(StorageException.class,
                () -> converter.readSave(good.replace("\"HARD\"", "\"IMPOSSIBLE\""), "save"));
        assertThrows(StorageException.class,
                () -> converter.readSave(good.replace("2026-03-04T05:06:07", "yesterday"), "save"));
    }
}
