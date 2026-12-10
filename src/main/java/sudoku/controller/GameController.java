package sudoku.controller;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import sudoku.engine.hint.Hint;
import sudoku.engine.hint.HintProvider;
import sudoku.facade.GameFacade;
import sudoku.model.Difficulty;
import sudoku.state.GameState;
import sudoku.storage.StorageException;

/**
 * The game's workflows: what happens when the player starts a new or quick
 * game, resumes, saves, asks for a hint, or presses undo/redo.
 *
 * <p>The controller decides <em>what</em> to do and in what order: ask before
 * discarding progress (requirement 7), run the slow half of a start in the
 * background and the fast half after it, report errors, and ignore requests
 * while a game is loading. It talks to the screen only through
 * {@link GameView}, so the workflows can be tested without Swing.
 *
 * <p>Starting, resuming and saving go through the {@link GameFacade}; hints,
 * undo and redo go to {@link GameState}. Use from the UI thread only.
 */
public final class GameController {

    private final GameFacade facade;
    private final GameState state;
    private final TaskRunner runner;
    private GameView view;
    private boolean busy;

    /** @param runner runs the facade's slow half; {@code BackgroundTask::run} in the app */
    public GameController(GameFacade facade, GameState state, TaskRunner runner) {
        if (facade == null || state == null || runner == null) {
            throw new IllegalArgumentException("facade, state and runner must not be null");
        }
        this.facade = facade;
        this.state = state;
        this.runner = runner;
    }

    /** Connects the screen. Must be called before any workflow runs. */
    public void setView(GameView view) {
        if (view == null) {
            throw new IllegalArgumentException("view must not be null");
        }
        this.view = view;
    }

    /** True while a game is being generated or loaded; other requests are ignored meanwhile. */
    public boolean isBusy() {
        return busy;
    }

    // ------------------------------------------------------------------
    // Starting and resuming (use cases 1, 3, 4, 6)
    // ------------------------------------------------------------------

    /** New game: generate a puzzle at {@code difficulty}, asking first if there is unfinished progress. */
    public void newGame(Difficulty difficulty) {
        if (busy || !confirmDiscard()) {
            return;
        }
        runInBackground("Generating a new " + label(difficulty) + " puzzle…",
                "Could not start the game",
                () -> facade.createNewPuzzle(difficulty),
                puzzle -> {
                    facade.startGame(puzzle);
                    view().showStatus("New " + label(difficulty) + " game.");
                });
    }

    /** Quick game: a puzzle from the stored board, asking first if there is unfinished progress. */
    public void quickGame(Difficulty difficulty) {
        if (busy || !confirmDiscard()) {
            return;
        }
        runInBackground("Preparing a quick " + label(difficulty) + " game…",
                "Could not start the game",
                () -> facade.createQuickPuzzle(difficulty),
                puzzle -> {
                    facade.startGame(puzzle);
                    view().showStatus("Quick " + label(difficulty) + " game.");
                });
    }

    /** Resume: the player picks a save, confirms if needed, and it is loaded. */
    public void resume() {
        if (busy) {
            return;
        }
        List<String> saves;
        try {
            saves = facade.listSaves();
        } catch (StorageException e) {
            view().showError("Could not list saved games", messageOf(e));
            return;
        }
        if (saves.isEmpty()) {
            view().showMessage("Resume", "There are no saved games yet.");
            return;
        }
        Optional<String> choice = view().chooseSave(saves);
        if (choice.isEmpty() || !confirmDiscard()) {
            return;
        }
        String id = choice.get();
        runInBackground("Loading " + id + "…",
                "Could not resume the game",
                () -> facade.loadSave(id),
                saved -> {
                    facade.resumeGame(saved);
                    view().showStatus("Resumed " + id + ".");
                });
    }

    // ------------------------------------------------------------------
    // In-game actions
    // ------------------------------------------------------------------

    /** Save (requirement 8). Errors are shown, never thrown. */
    public void save() {
        if (busy) {
            return;
        }
        try {
            String id = facade.saveGame();
            view().showStatus("Saved as " + id + ".");
        } catch (StorageException | IllegalStateException e) {
            view().showError("Could not save the game", messageOf(e));
        }
    }

    /** Hint (use case 2) for the selected cell, with a status line saying how it was found. */
    public void hint() {
        if (busy) {
            return;
        }
        if (!state.isLoaded() || !state.hasSelection()) {
            view().showStatus("Select an empty cell first, then press Hint.");
            return;
        }
        Optional<Hint> result = state.applyHint();
        if (result.isEmpty()) {
            view().showStatus("Hints only work on an empty cell.");
            return;
        }
        Hint h = result.get();
        String source = HintProvider.SOURCE_SOLUTION.equals(h.source())
                ? "from the solution"
                : "the only digit missing from its " + h.source();
        view().showStatus("Hint: " + h.value() + " (" + source + ").");
    }

    /** Undo (use case 5). */
    public void undo() {
        if (!busy) {
            state.undo();
        }
    }

    /** Redo (use case 5). */
    public void redo() {
        if (!busy) {
            state.redo();
        }
    }

    // ------------------------------------------------------------------
    // Internals
    // ------------------------------------------------------------------

    /** Requirement 7: only ask when there is unfinished progress. */
    private boolean confirmDiscard() {
        return !state.hasUnfinishedProgress() || view().confirmDiscard();
    }

    /** Slow half through the runner, fast half after it; busy meanwhile. */
    private <T> void runInBackground(String busyMessage, String errorTitle,
                                     Callable<T> slow, Consumer<T> fast) {
        setBusy(true);
        view().showStatus(busyMessage);
        runner.run(slow, fast,
                error -> {
                    view().showStatus("Something went wrong; the current game was kept.");
                    view().showError(errorTitle, messageOf(error));
                },
                () -> setBusy(false));
    }

    private void setBusy(boolean busy) {
        GameView v = view();
        this.busy = busy;
        v.setBusy(busy);
    }

    private GameView view() {
        if (view == null) {
            throw new IllegalStateException("no view: call setView first");
        }
        return view;
    }

    private static String messageOf(Throwable error) {
        return error.getMessage() == null ? error.toString() : error.getMessage();
    }

    static String label(Difficulty d) {
        return d.name().charAt(0) + d.name().substring(1).toLowerCase();
    }
}
