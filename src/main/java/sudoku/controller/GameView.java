package sudoku.controller;

import java.util.List;
import java.util.Optional;

/**
 * What the {@link GameController} needs from the screen. The Swing
 * {@code ControlPanel} implements it with dialogs and a status line; tests
 * implement it with scripted answers, so the workflows run without a window.
 */
public interface GameView {

    /** Asks whether to throw away the unfinished game. True means yes, discard it. */
    boolean confirmDiscard();

    /** Lets the player pick one of {@code saveIds} (newest first). Empty if they cancel. */
    Optional<String> chooseSave(List<String> saveIds);

    /** Shows a short message in the status line. */
    void showStatus(String message);

    /** Shows an information message the player must acknowledge. */
    void showMessage(String title, String message);

    /** Shows an error the player must acknowledge. */
    void showError(String title, String message);

    /**
     * Called with true when slow work starts and false when it ends. While busy,
     * the view disables its controls and board input.
     */
    void setBusy(boolean busy);
}
