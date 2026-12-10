package sudoku.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * A {@link GameView} with scripted answers that records everything the
 * controller shows, so workflows can be tested without a window.
 */
public final class ScriptedView implements GameView {

    /** Answer to "discard progress?". */
    public boolean discardAnswer = true;
    /** Answer to "choose a save"; null means the player cancels. */
    public String saveChoice;

    public int confirmCount;
    public final List<String> statuses = new ArrayList<>();
    public final List<String> messages = new ArrayList<>();
    public final List<String> errors = new ArrayList<>();
    public final List<Boolean> busyChanges = new ArrayList<>();

    @Override
    public boolean confirmDiscard() {
        confirmCount++;
        return discardAnswer;
    }

    @Override
    public Optional<String> chooseSave(List<String> saveIds) {
        return Optional.ofNullable(saveChoice);
    }

    @Override
    public void showStatus(String message) {
        statuses.add(message);
    }

    @Override
    public void showMessage(String title, String message) {
        messages.add(message);
    }

    @Override
    public void showError(String title, String message) {
        errors.add(title + ": " + message);
    }

    @Override
    public void setBusy(boolean busy) {
        busyChanges.add(busy);
    }

    public String lastStatus() {
        return statuses.isEmpty() ? null : statuses.get(statuses.size() - 1);
    }

    /** Runs everything at once on the calling thread, the way a finished background task would. */
    public static final TaskRunner IMMEDIATE = new TaskRunner() {
        @Override
        public <T> void run(Callable<T> slow, Consumer<T> onSuccess, Consumer<Throwable> onFailure,
                            Runnable always) {
            try {
                onSuccess.accept(slow.call());
            } catch (Exception e) {
                onFailure.accept(e);
            } finally {
                always.run();
            }
        }
    };
}
