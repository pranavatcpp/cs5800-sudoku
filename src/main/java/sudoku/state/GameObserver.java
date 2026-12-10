package sudoku.state;

/**
 * Observer pattern: notified by {@link GameState} when the game changes.
 *
 * <p>Game State only knows this interface, never the UI classes, so the UI can
 * change without touching game logic. Every method has an empty default, so an
 * observer only overrides the events it cares about.
 *
 * <p>Notifications arrive on whatever thread changed the Game State. In the
 * Swing app that is always the UI (event dispatch) thread.
 */
public interface GameObserver {

    /** A new, quick or resumed game was loaded. */
    default void onGameLoaded(GameState state) {
    }

    /** Cell values changed: a move, undo, redo or hint. */
    default void onBoardChanged(GameState state) {
    }

    /** The selected cell changed. */
    default void onSelectionChanged(GameState state) {
    }

    /** The board just became solved (requirement 2). */
    default void onGameSolved(GameState state) {
    }
}
