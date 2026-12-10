package sudoku.ui;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

/**
 * Runs slow work off Swing's UI thread, then hands the result back on it.
 *
 * <p>Puzzle generation and save loading run in {@code slow}, on a background
 * thread, so the window never freezes. {@code onSuccess}, {@code onFailure} and
 * {@code always} run on the UI thread (the event dispatch thread), the only
 * thread allowed to touch Game State and Swing components.
 *
 * <p>{@code BackgroundTask::run} is the app's {@link sudoku.controller.TaskRunner}.
 */
public final class BackgroundTask {

    private BackgroundTask() {
    }

    /**
     * @param slow      runs on a background thread; must not touch Game State or Swing
     * @param onSuccess runs on the UI thread with the result
     * @param onFailure runs on the UI thread if {@code slow} or {@code onSuccess} throws
     * @param always    runs on the UI thread last, whatever happened (e.g. re-enable controls)
     */
    public static <T> SwingWorker<T, Void> run(Callable<T> slow, Consumer<T> onSuccess,
                                         Consumer<Throwable> onFailure, Runnable always) {
        SwingWorker<T, Void> worker = new SwingWorker<>() {
            @Override
            protected T doInBackground() throws Exception {
                return slow.call();
            }

            @Override
            protected void done() {
                try {
                    onSuccess.accept(get());
                } catch (ExecutionException e) {
                    onFailure.accept(e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    onFailure.accept(e);
                } catch (RuntimeException e) {
                    onFailure.accept(e);
                } finally {
                    always.run();
                }
            }
        };
        worker.execute();
        return worker;
    }
}
