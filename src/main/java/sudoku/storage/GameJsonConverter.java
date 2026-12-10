package sudoku.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import sudoku.engine.hint.Hint;
import sudoku.model.Board;
import sudoku.model.Difficulty;
import sudoku.model.Puzzle;

/**
 * Converts between the game's objects and the JSON text in its files. It knows
 * the JSON shapes and nothing about files or Sudoku rules.
 *
 * <p>It checks only the <em>form</em> of the data: valid JSON, required fields
 * present, 9×9 grids of digits 0–9, a known difficulty, a readable date.
 * Whether the content makes sense as Sudoku is {@link GameDataValidator}'s job.
 * Every problem is reported as a {@link StorageException}.
 */
final class GameJsonConverter {

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    // ------------------------------------------------------------------
    // Grids
    // ------------------------------------------------------------------

    /** {@code {"grid": [[...]]}} → board; non-zero values are givens. */
    Board readGrid(String json, String what) {
        GridFile file = parse(json, GridFile.class, what);
        return toBoard(file.grid, what);
    }

    /** {@code {"grids": [[[...]], ...]}} → boards, in file order. */
    List<Board> readGrids(String json, String what) {
        GeneratedFile file = parse(json, GeneratedFile.class, what);
        List<Board> boards = new ArrayList<>();
        if (file.grids != null) {
            for (int[][] grid : file.grids) {
                boards.add(toBoard(grid, what));
            }
        }
        return boards;
    }

    String writeGrids(List<Board> boards) {
        GeneratedFile file = new GeneratedFile();
        for (Board board : boards) {
            file.grids.add(board.toValues());
        }
        return gson.toJson(file);
    }

    // ------------------------------------------------------------------
    // Saved games
    // ------------------------------------------------------------------

    String writeSave(SavedGame game) {
        SaveFile file = new SaveFile();
        file.savedAt = game.getSavedAt().toString();
        file.difficulty = game.getPuzzle().getDifficulty().name();
        file.solution = game.getPuzzle().getSolution().toValues();
        file.start = game.getPuzzle().getStart().toValues();
        file.entries = game.getEntries();
        file.hints = new ArrayList<>();
        for (Hint hint : game.getHints()) {
            HintEntry entry = new HintEntry();
            entry.row = hint.row();
            entry.col = hint.col();
            entry.value = hint.value();
            entry.source = hint.source();
            file.hints.add(entry);
        }
        return gson.toJson(file);
    }

    SavedGame readSave(String json, String what) {
        SaveFile file = parse(json, SaveFile.class, what);
        try {
            Board solution = toBoard(file.solution, what + " solution");
            Board start = toBoard(file.start, what + " start board");
            Puzzle puzzle = new Puzzle(solution, start, Difficulty.valueOf(file.difficulty));
            List<Hint> hints = new ArrayList<>();
            if (file.hints != null) {
                for (HintEntry h : file.hints) {
                    hints.add(new Hint(h.row, h.col, h.value, h.source));
                }
            }
            int[][] entries = file.entries == null ? new int[Board.SIZE][Board.SIZE] : file.entries;
            return new SavedGame(LocalDateTime.parse(file.savedAt), puzzle, entries, hints);
        } catch (IllegalArgumentException | NullPointerException | DateTimeParseException e) {
            throw new StorageException(what + " is damaged", e);
        }
    }

    // ------------------------------------------------------------------
    // Internals
    // ------------------------------------------------------------------

    private <T> T parse(String json, Class<T> type, String what) {
        T result;
        try {
            result = gson.fromJson(json, type);
        } catch (JsonParseException e) {
            throw new StorageException(what + " is not valid JSON", e);
        }
        if (result == null) {
            throw new StorageException(what + " is empty");
        }
        return result;
    }

    private static Board toBoard(int[][] grid, String what) {
        try {
            return Board.fromGivens(grid);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new StorageException(what + " is not a 9×9 grid of digits 0–9", e);
        }
    }

    // ------------------------------------------------------------------
    // JSON shapes. Plain fields so the files stay simple to read and edit.
    // ------------------------------------------------------------------

    /** {@code prototype.json}: {"grid": [[...9 rows...]]} */
    private static final class GridFile {
        int[][] grid;
    }

    /** {@code generated.json}: {"grids": [ [[...]], [[...]] ]} */
    private static final class GeneratedFile {
        List<int[][]> grids = new ArrayList<>();
    }

    private static final class HintEntry {
        int row;
        int col;
        int value;
        String source;
    }

    /** One saved game. The start board's non-zero values are the original givens. */
    private static final class SaveFile {
        String savedAt;
        String difficulty;
        int[][] solution;
        int[][] start;
        int[][] entries;
        List<HintEntry> hints;
    }
}
