package sudoku.state;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

/**
 * Command + Memento: the single undo/redo history. This is the memento's
 * <i>caretaker</i>: it stores snapshots without ever looking inside them.
 *
 * <ul>
 *   <li><b>run</b>: execute the command, push it (with the snapshot from
 *       before it) onto the undo stack, and clear the redo stack.</li>
 *   <li><b>undo</b>: move the newest entry from the undo stack to the redo stack
 *       and hand it back, so Game State can restore its snapshot.</li>
 *   <li><b>redo</b>: move the newest redo entry back to the undo stack and hand
 *       it back, so Game State can run its command again.</li>
 * </ul>
 */
final class CommandHistory {

    private final Deque<HistoryEntry> undoStack = new ArrayDeque<>();
    private final Deque<HistoryEntry> redoStack = new ArrayDeque<>();

    /** Runs {@code command} and records it with the snapshot taken before it. */
    void run(Command command, GameMemento before) {
        command.execute();
        undoStack.push(new HistoryEntry(command, before));
        redoStack.clear();
    }

    Optional<HistoryEntry> undo() {
        if (undoStack.isEmpty()) {
            return Optional.empty();
        }
        HistoryEntry entry = undoStack.pop();
        redoStack.push(entry);
        return Optional.of(entry);
    }

    Optional<HistoryEntry> redo() {
        if (redoStack.isEmpty()) {
            return Optional.empty();
        }
        HistoryEntry entry = redoStack.pop();
        undoStack.push(entry);
        return Optional.of(entry);
    }

    /** Used when a hint is applied, so redo can't replay a move onto the newly locked cell. */
    void clearRedo() {
        redoStack.clear();
    }

    void clear() {
        undoStack.clear();
        redoStack.clear();
    }

    boolean canUndo() {
        return !undoStack.isEmpty();
    }

    boolean canRedo() {
        return !redoStack.isEmpty();
    }

    int undoCount() {
        return undoStack.size();
    }

    int redoCount() {
        return redoStack.size();
    }
}
