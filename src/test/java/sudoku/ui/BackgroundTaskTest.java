package sudoku.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

/** Slow work runs off the UI thread; results and errors come back on it. */
class BackgroundTaskTest {

    @Test
    void slowHalfRunsOffTheUiThreadAndFastHalfRunsOnIt() throws Exception {
        AtomicBoolean slowOnUiThread = new AtomicBoolean(true);
        AtomicBoolean fastOnUiThread = new AtomicBoolean(false);
        AtomicReference<String> result = new AtomicReference<>();
        CountDownLatch finished = new CountDownLatch(1);

        SwingUtilities.invokeAndWait(() -> BackgroundTask.run(
                () -> {
                    slowOnUiThread.set(SwingUtilities.isEventDispatchThread());
                    return "puzzle";
                },
                value -> {
                    fastOnUiThread.set(SwingUtilities.isEventDispatchThread());
                    result.set(value);
                },
                error -> { },
                finished::countDown));

        assertTrue(finished.await(5, TimeUnit.SECONDS));
        assertFalse(slowOnUiThread.get(), "generation must not run on the UI thread");
        assertTrue(fastOnUiThread.get(), "loading Game State must run on the UI thread");
        assertEquals("puzzle", result.get());
    }

    @Test
    void failureIsReportedOnTheUiThreadAndAlwaysStillRuns() throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        AtomicBoolean errorOnUiThread = new AtomicBoolean(false);
        AtomicBoolean successCalled = new AtomicBoolean(false);
        CountDownLatch finished = new CountDownLatch(1);

        BackgroundTask.<String>run(
                () -> {
                    throw new IllegalStateException("could not generate");
                },
                value -> successCalled.set(true),
                e -> {
                    errorOnUiThread.set(SwingUtilities.isEventDispatchThread());
                    error.set(e);
                },
                finished::countDown);

        assertTrue(finished.await(5, TimeUnit.SECONDS));
        assertFalse(successCalled.get());
        assertTrue(errorOnUiThread.get());
        assertEquals("could not generate", error.get().getMessage());
    }
}
