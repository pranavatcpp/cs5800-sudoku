package sudoku.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import sudoku.engine.SudokuChecker;
import sudoku.engine.hint.Hint;
import sudoku.model.Board;
import sudoku.model.Difficulty;
import sudoku.model.Puzzle;

/**
 * Reads and writes the game's JSON files.
 *
 * <pre>
 * &lt;dataDir&gt;/grids/prototype.json   the pre-built full board for quick games
 * &lt;dataDir&gt;/grids/generated.json   full boards made for new games
 * &lt;dataDir&gt;/saves/&lt;id&gt;.json        one file per saved game, id = yyyy-MM-dd_HH-mm-ss
 * </pre>
 *
 * <p>Every problem (missing file, bad JSON, invalid board) is reported as a
 * {@link StorageException}, so the UI can show one kind of error message.
 */
public final class GameStorage {

    /** Save ids are the save time; a "-2", "-3"... suffix is added if two saves share a second. */
    public static final DateTimeFormatter ID_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

    private static final Pattern ID_PATTERN = Pattern.compile("\\d{4}-\\d{2}-\\d{2}_\\d{2}-\\d{2}-\\d{2}(-\\d+)?");
    private static final String JSON = ".json";

    private final Path gridsDir;
    private final Path savesDir;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final SudokuChecker checker = new SudokuChecker();

    /** @param dataDir the folder holding {@code grids/} and {@code saves/} */
    public GameStorage(Path dataDir) {
        if (dataDir == null) {
            throw new IllegalArgumentException("dataDir must not be null");
        }
        this.gridsDir = dataDir.resolve("grids");
        this.savesDir = dataDir.resolve("saves");
    }

    // ------------------------------------------------------------------
    // Grids
    // ------------------------------------------------------------------

    /** The pre-built full board used as the prototype for quick games. */
    public Board loadPrototypeGrid() {
        GridFile file = read(gridsDir.resolve("prototype.json"), GridFile.class);
        Board board = toBoard(file == null ? null : file.grid, "prototype grid");
        requireSolved(board, "prototype grid");
        return board;
    }

    /** Appends a full, valid board to {@code generated.json}. */
    public void saveCompletedGrid(Board board) {
        requireSolved(board, "completed grid");
        Path path = gridsDir.resolve("generated.json");
        GeneratedFile file = Files.exists(path) ? read(path, GeneratedFile.class) : null;
        if (file == null || file.grids == null) {
            file = new GeneratedFile();
        }
        file.grids.add(board.toValues());
        write(path, file);
    }

    /** Every board saved with {@link #saveCompletedGrid(Board)}, oldest first. */
    public List<Board> loadCompletedGrids() {
        Path path = gridsDir.resolve("generated.json");
        if (!Files.exists(path)) {
            return List.of();
        }
        GeneratedFile file = read(path, GeneratedFile.class);
        List<Board> boards = new ArrayList<>();
        if (file != null && file.grids != null) {
            for (int[][] grid : file.grids) {
                boards.add(toBoard(grid, "generated grid"));
            }
        }
        return boards;
    }

    // ------------------------------------------------------------------
    // Saved games (requirement 8)
    // ------------------------------------------------------------------

    /**
     * Writes a saved game to {@code saves/<id>.json}.
     *
     * @return the save's id, made from its save time
     */
    public String saveGame(SavedGame game) {
        if (game == null) {
            throw new IllegalArgumentException("game must not be null");
        }
        String base = ID_FORMAT.format(game.getSavedAt());
        String id = base;
        for (int n = 2; Files.exists(savePath(id)); n++) {
            id = base + "-" + n;
        }
        write(savePath(id), SaveFile.from(game));
        return id;
    }

    /** Reads the saved game with this id. */
    public SavedGame loadGame(String id) {
        checkId(id);
        Path path = savePath(id);
        if (!Files.exists(path)) {
            throw new StorageException("no saved game called " + id);
        }
        SaveFile file = read(path, SaveFile.class);
        if (file == null) {
            throw new StorageException("save " + id + " is empty");
        }
        return file.toSavedGame(id, this);
    }

    /** The ids of all saved games, newest first. */
    public List<String> listSaves() {
        if (!Files.isDirectory(savesDir)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(savesDir)) {
            return files
                    .map(p -> p.getFileName().toString())
                    .filter(name -> name.endsWith(JSON))
                    .map(name -> name.substring(0, name.length() - JSON.length()))
                    .filter(id -> ID_PATTERN.matcher(id).matches())
                    .sorted(Comparator.comparing(GameStorage::sortKey).reversed())
                    .toList();
        } catch (IOException e) {
            throw new StorageException("could not list saved games", e);
        }
    }

    // ------------------------------------------------------------------
    // Internals
    // ------------------------------------------------------------------

    private Path savePath(String id) {
        return savesDir.resolve(id + JSON);
    }

    /** Sorts "…-10" after "…-9": the base time, then the numeric suffix. */
    private static String sortKey(String id) {
        int dash = id.indexOf('-', 19);
        String suffix = dash < 0 ? "1" : id.substring(dash + 1);
        return id.substring(0, 19) + String.format("%05d", Integer.parseInt(suffix));
    }

    private static void checkId(String id) {
        if (id == null || !ID_PATTERN.matcher(id).matches()) {
            throw new StorageException("not a valid save id: " + id);
        }
    }

    private <T> T read(Path path, Class<T> type) {
        try {
            return gson.fromJson(Files.readString(path, StandardCharsets.UTF_8), type);
        } catch (IOException e) {
            throw new StorageException("could not read " + path.getFileName(), e);
        } catch (JsonParseException e) {
            throw new StorageException(path.getFileName() + " is not valid JSON", e);
        }
    }

    private void write(Path path, Object content) {
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, gson.toJson(content), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new StorageException("could not write " + path.getFileName(), e);
        }
    }

    /** Builds a board where non-zero values are givens. Rejects anything that isn't a 9×9 array of 0–9. */
    Board toBoard(int[][] grid, String what) {
        try {
            return Board.fromGivens(grid);
        } catch (IllegalArgumentException e) {
            throw new StorageException(what + " is not a 9×9 grid of digits 0–9", e);
        }
    }

    private void requireSolved(Board board, String what) {
        if (board == null || !checker.isSolved(board)) {
            throw new StorageException(what + " must be a full, valid board");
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

        static SaveFile from(SavedGame game) {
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
            return file;
        }

        SavedGame toSavedGame(String id, GameStorage storage) {
            try {
                Board sol = storage.toBoard(solution, "save " + id + " solution");
                Board st = storage.toBoard(start, "save " + id + " start board");
                Puzzle puzzle = new Puzzle(sol, st, Difficulty.valueOf(difficulty));
                List<Hint> hintList = new ArrayList<>();
                if (hints != null) {
                    for (HintEntry h : hints) {
                        hintList.add(new Hint(h.row, h.col, h.value, h.source));
                    }
                }
                return new SavedGame(LocalDateTime.parse(savedAt), puzzle,
                        entries == null ? new int[Board.SIZE][Board.SIZE] : entries, hintList);
            } catch (IllegalArgumentException | NullPointerException | DateTimeParseException e) {
                throw new StorageException("save " + id + " is damaged", e);
            }
        }
    }
}
