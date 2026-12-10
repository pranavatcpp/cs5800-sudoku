package sudoku.storage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import sudoku.model.Board;

/**
 * Handles the game's files: where they live, what they're called, and
 * reading and writing their text.
 *
 * <pre>
 * &lt;dataDir&gt;/grids/prototype.json   the pre-built full board for quick games
 * &lt;dataDir&gt;/grids/generated.json   full boards made for new games
 * &lt;dataDir&gt;/saves/&lt;id&gt;.json        one file per saved game, id = yyyy-MM-dd_HH-mm-ss
 * </pre>
 *
 * <p>Turning that text into objects is done by {@link GameJsonConverter}, and
 * checking that the content makes sense is done by {@link GameDataValidator}.
 * Data is validated before every write and after every read.
 *
 * <p>Every problem (missing file, bad JSON, invalid content) is reported as a
 * {@link StorageException}, so the UI can show one kind of error message.
 */
public final class GameStorage {

    /** Save ids are the save time; a "-2", "-3"... suffix is added if two saves share a second. */
    public static final DateTimeFormatter ID_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

    private static final Pattern ID_PATTERN = Pattern.compile("\\d{4}-\\d{2}-\\d{2}_\\d{2}-\\d{2}-\\d{2}(-\\d+)?");
    private static final String JSON = ".json";

    private final Path gridsDir;
    private final Path savesDir;
    private final GameJsonConverter converter = new GameJsonConverter();
    private final GameDataValidator validator = new GameDataValidator();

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
        Board board = converter.readGrid(readText(prototypePath()), "prototype grid");
        validator.requireSolvedGrid(board, "prototype grid");
        return board;
    }

    /** Appends a full, valid board to {@code generated.json}. */
    public void saveCompletedGrid(Board board) {
        validator.requireSolvedGrid(board, "completed grid");
        List<Board> boards = new ArrayList<>(loadCompletedGrids());
        boards.add(board);
        writeText(generatedPath(), converter.writeGrids(boards));
    }

    /** Every board saved with {@link #saveCompletedGrid(Board)}, oldest first. */
    public List<Board> loadCompletedGrids() {
        if (!Files.exists(generatedPath())) {
            return List.of();
        }
        return converter.readGrids(readText(generatedPath()), "generated grids");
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
        validator.requireValidSave(game, "game to save");
        String base = ID_FORMAT.format(game.getSavedAt());
        String id = base;
        for (int n = 2; Files.exists(savePath(id)); n++) {
            id = base + "-" + n;
        }
        writeText(savePath(id), converter.writeSave(game));
        return id;
    }

    /** Reads the saved game with this id. */
    public SavedGame loadGame(String id) {
        checkId(id);
        Path path = savePath(id);
        if (!Files.exists(path)) {
            throw new StorageException("no saved game called " + id);
        }
        String what = "save " + id;
        SavedGame game = converter.readSave(readText(path), what);
        validator.requireValidSave(game, what);
        return game;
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
    // Files
    // ------------------------------------------------------------------

    private Path prototypePath() {
        return gridsDir.resolve("prototype.json");
    }

    private Path generatedPath() {
        return gridsDir.resolve("generated.json");
    }

    private Path savePath(String id) {
        return savesDir.resolve(id + JSON);
    }

    /** Sorts "…-10" after "…-9": the base time, then the numeric suffix. */
    private static String sortKey(String id) {
        int dash = id.indexOf('-', 19);
        String suffix = dash < 0 ? "1" : id.substring(dash + 1);
        return id.substring(0, 19) + String.format("%05d", Integer.parseInt(suffix));
    }

    /** Only ids in the date-time format are accepted, so a save id can never point outside {@code saves/}. */
    private static void checkId(String id) {
        if (id == null || !ID_PATTERN.matcher(id).matches()) {
            throw new StorageException("not a valid save id: " + id);
        }
    }

    private static String readText(Path path) {
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new StorageException("could not read " + path.getFileName(), e);
        }
    }

    private static void writeText(Path path, String text) {
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, text, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new StorageException("could not write " + path.getFileName(), e);
        }
    }
}
