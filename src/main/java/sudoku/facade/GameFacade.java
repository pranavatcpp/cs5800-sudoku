package sudoku.facade;

import java.util.List;
import sudoku.engine.creation.PrototypePuzzleCreator;
import sudoku.engine.creation.PuzzleCreator;
import sudoku.engine.creation.ScratchPuzzleCreator;
import sudoku.model.Difficulty;
import sudoku.model.Puzzle;
import sudoku.state.GameState;
import sudoku.storage.GameStorage;
import sudoku.storage.SavedGame;
import sudoku.storage.StorageException;

/**
 * Facade pattern: the single entry point for starting or resuming a game.
 * The UI never deals with the puzzle creators or the storage directly.
 *
 * <p>Each way of starting a game is split in two halves so the slow work can
 * run off Swing's UI thread without freezing the window:
 * <ul>
 *   <li><b>Slow half</b> ({@link #createNewPuzzle}, {@link #createQuickPuzzle},
 *       {@link #loadSave}): safe on a background thread. Never touches
 *       Game State or Swing.</li>
 *   <li><b>Fast half</b> ({@link #startGame}, {@link #resumeGame}): run on the UI
 *       thread. Loads Game State, which notifies the observers.</li>
 * </ul>
 *
 * <p>In-game actions (moves, undo, redo, hints, save) go straight to {@link GameState}.
 */
public final class GameFacade {

    private final GameState gameState;
    private final GameStorage storage;
    private final PuzzleCreator scratchCreator;
    private final PuzzleCreator prototypeCreator;

    /**
     * @param scratchCreator   makes new-game puzzles from a freshly generated board
     * @param prototypeCreator makes quick-game puzzles from the stored board
     */
    public GameFacade(GameState gameState, GameStorage storage,
                      PuzzleCreator scratchCreator, PuzzleCreator prototypeCreator) {
        if (gameState == null || storage == null || scratchCreator == null || prototypeCreator == null) {
            throw new IllegalArgumentException("all arguments must be non-null");
        }
        this.gameState = gameState;
        this.storage = storage;
        this.scratchCreator = scratchCreator;
        this.prototypeCreator = prototypeCreator;
    }

    /**
     * The standard wiring: a random scratch creator, and a prototype creator
     * built from the stored prototype board.
     *
     * @throws StorageException if the prototype board can't be loaded
     */
    public static GameFacade create(GameState gameState, GameStorage storage) {
        return new GameFacade(gameState, storage,
                new ScratchPuzzleCreator(),
                new PrototypePuzzleCreator(storage.loadPrototypeGrid()));
    }

    // ------------------------------------------------------------------
    // Slow half: background thread
    // ------------------------------------------------------------------

    /**
     * New game (use cases 1 and 3): generates a full board and turns it into a
     * puzzle. The full board is also stored in {@code generated.json}.
     * Doesn't touch Game State.
     */
    public Puzzle createNewPuzzle(Difficulty difficulty) {
        Puzzle puzzle = scratchCreator.create(difficulty);
        try {
            storage.saveCompletedGrid(puzzle.getSolution());
        } catch (StorageException e) {
            // Keeping a copy of the board is a convenience; a failed write must not stop the game.
            System.err.println("Could not store the generated board: " + e.getMessage());
        }
        return puzzle;
    }

    /** Quick game (use case 4): a puzzle from the stored prototype board. Doesn't touch Game State. */
    public Puzzle createQuickPuzzle(Difficulty difficulty) {
        return prototypeCreator.create(difficulty);
    }

    /** Resume, first half: reads a saved game. Doesn't touch Game State. */
    public SavedGame loadSave(String id) {
        return storage.loadGame(id);
    }

    /** Ids of all saved games, newest first. */
    public List<String> listSaves() {
        return storage.listSaves();
    }

    // ------------------------------------------------------------------
    // Fast half: UI thread
    // ------------------------------------------------------------------

    /** Loads a new or quick puzzle into Game State. Observers get {@code onGameLoaded}. */
    public void startGame(Puzzle puzzle) {
        gameState.load(puzzle);
    }

    /**
     * Resume, second half: restores the original puzzle, the player's entries
     * and the hints (locked) in Game State. Observers get {@code onGameLoaded}.
     */
    public void resumeGame(SavedGame saved) {
        if (saved == null) {
            throw new IllegalArgumentException("saved must not be null");
        }
        gameState.restore(saved.getPuzzle(), saved.getEntries(), saved.getHints());
    }
}
