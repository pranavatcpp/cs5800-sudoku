package sudoku.controller;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * Runs slow work and hands back the result. In the app this is
 * {@code BackgroundTask::run}: {@code slow} runs on a background thread and
 * the callbacks run on Swing's UI thread. Tests pass a runner that does
 * everything at once on the calling thread.
 */
@FunctionalInterface
public interface TaskRunner {

    /**
     * @param slow      the slow work; must not touch Game State or Swing
     * @param onSuccess receives the result
     * @param onFailure receives the error if {@code slow} or {@code onSuccess} throws
     * @param always    runs last, whatever happened
     */
    <T> void run(Callable<T> slow, Consumer<T> onSuccess, Consumer<Throwable> onFailure, Runnable always);
}
