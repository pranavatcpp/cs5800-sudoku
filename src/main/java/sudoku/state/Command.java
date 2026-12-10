package sudoku.state;

/**
 * Command pattern: one player move, packaged as an object so it can be stored
 * in the history and run again on redo.
 *
 * <p>Undo does not need an {@code undo()} method here: the history keeps a
 * {@link GameMemento} snapshot taken just before each command and restores it.
 * Hints are deliberately <b>not</b> commands, so they can't be undone.
 */
public interface Command {

    /** Applies the move to the game state. */
    void execute();
}
