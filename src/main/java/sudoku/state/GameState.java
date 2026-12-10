package sudoku.state;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import sudoku.engine.SudokuChecker;
import sudoku.engine.hint.Hint;
import sudoku.engine.hint.HintProvider;
import sudoku.model.Board;
import sudoku.model.Cell;
import sudoku.model.CellOrigin;
import sudoku.model.Puzzle;
import sudoku.storage.GameStorage;
import sudoku.storage.SavedGame;

/**
 * The current game: the puzzle, the board as the player has filled it, the
 * selected cell, the hints used, and the undo/redo history.
 *
 * <p>Patterns:
 * <ul>
 *   <li><b>Command</b>: every move runs as a {@link Command} through the {@link CommandHistory}.</li>
 *   <li><b>Memento</b>: this class is the originator; a {@link GameMemento} is taken before every move.</li>
 *   <li><b>Observer</b>: this class is the subject; {@link GameObserver}s are told about every change.</li>
 * </ul>
 *
 * <p>Rules this class enforces:
 * <ul>
 *   <li>Locked cells (givens and hints) can't be changed (requirement 4).</li>
 *   <li>Entries are never checked against the solution: a wrong digit is stored
 *       without any alert. Only rule conflicts are reported (requirement 6).</li>
 *   <li>Hints are not commands: they can't be undone, they clear the redo stack,
 *       and they are put back after every snapshot restore, so undo never removes one.</li>
 * </ul>
 *
 * <p>Not thread-safe: use it from one thread only (the Swing UI thread in the app).
 */
public final class GameState {

    /** Row/column value meaning no cell is selected. */
    public static final int NO_SELECTION = -1;

    private final SudokuChecker checker;
    private final HintProvider hintProvider;
    private final GameStorage storage;
    private final CommandHistory history = new CommandHistory();
    private final List<GameObserver> observers = new ArrayList<>();
    private final List<Hint> hints = new ArrayList<>();

    private Puzzle puzzle;
    private Board board;
    private Board solution;
    private int selectedRow = NO_SELECTION;
    private int selectedCol = NO_SELECTION;
    private Set<Cell> conflicts = Set.of();
    private boolean solved;

    /** A game state that can't save (no storage). Used in tests. */
    public GameState() {
        this(new SudokuChecker(), new HintProvider(), null);
    }

    /** A game state that saves through {@code storage}. */
    public GameState(GameStorage storage) {
        this(new SudokuChecker(), new HintProvider(), storage);
    }

    /** @param storage where {@link #save()} writes; may be null if saving isn't needed */
    public GameState(SudokuChecker checker, HintProvider hintProvider, GameStorage storage) {
        if (checker == null || hintProvider == null) {
            throw new IllegalArgumentException("checker and hintProvider must not be null");
        }
        this.checker = checker;
        this.hintProvider = hintProvider;
        this.storage = storage;
    }

    // ------------------------------------------------------------------
    // Game lifecycle
    // ------------------------------------------------------------------

    /** Starts a fresh game from {@code puzzle}: no entries, no hints, empty history. */
    public void load(Puzzle puzzle) {
        restore(puzzle, new int[Board.SIZE][Board.SIZE], List.of());
    }

    /**
     * Restores a saved game: the puzzle, the player's entries, and the hints
     * used. Hinted cells come back locked. The history starts empty.
     *
     * @param userEntries 9×9 array; 0 where the player has no entry
     * @param savedHints  hints used before saving
     * @throws IllegalArgumentException if an entry or hint lands on a given cell,
     *         a hint overlaps an entry, or a hint doesn't match the solution
     */
    public void restore(Puzzle puzzle, int[][] userEntries, List<Hint> savedHints) {
        if (puzzle == null || userEntries == null || savedHints == null) {
            throw new IllegalArgumentException("puzzle, userEntries and savedHints must not be null");
        }
        Board start = puzzle.getStart();
        Board sol = puzzle.getSolution();
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                int v = userEntries[r][c];
                if (v == Cell.EMPTY) {
                    continue;
                }
                Cell cell = start.getCell(r, c);
                if (cell.isLocked()) {
                    throw new IllegalArgumentException("entry on given cell (" + r + "," + c + ")");
                }
                cell.setValue(v);
                cell.setOrigin(CellOrigin.USER);
            }
        }
        for (Hint hint : savedHints) {
            Cell cell = start.getCell(hint.row(), hint.col());
            if (!cell.isEmpty()) {
                throw new IllegalArgumentException(
                        "hint on a filled cell (" + hint.row() + "," + hint.col() + ")");
            }
            if (hint.value() != sol.getCell(hint.row(), hint.col()).getValue()) {
                throw new IllegalArgumentException(
                        "hint does not match the solution at (" + hint.row() + "," + hint.col() + ")");
            }
            cell.setValue(hint.value());
            cell.setOrigin(CellOrigin.HINT);
        }

        this.puzzle = puzzle;
        this.board = start;
        this.solution = sol;
        this.hints.clear();
        this.hints.addAll(savedHints);
        this.history.clear();
        this.selectedRow = NO_SELECTION;
        this.selectedCol = NO_SELECTION;
        recompute();
        observers().forEach(o -> o.onGameLoaded(this));
    }

    /**
     * Saves the current game straight to storage (requirement 8): the
     * original puzzle, the player's entries and the hints, stamped with the
     * current date and time. The Puzzle Engine plays no part in saving.
     *
     * @return the save's id
     * @throws IllegalStateException if no game is loaded or there is no storage
     * @throws sudoku.storage.StorageException if the file can't be written
     */
    public String save() {
        return save(LocalDateTime.now());
    }

    /** {@link #save()} with an explicit time, so tests get predictable ids. */
    public String save(LocalDateTime at) {
        requireLoaded();
        if (storage == null) {
            throw new IllegalStateException("this game state has no storage to save to");
        }
        return storage.saveGame(new SavedGame(at, puzzle, getUserEntries(), hints));
    }

    // ------------------------------------------------------------------
    // Queries
    // ------------------------------------------------------------------

    public boolean isLoaded() {
        return puzzle != null;
    }

    public Puzzle getPuzzle() {
        return puzzle;
    }

    /** A copy of the current board. */
    public Board getBoard() {
        requireLoaded();
        return board.copy();
    }

    public int getValue(int row, int col) {
        requireLoaded();
        return board.getCell(row, col).getValue();
    }

    public CellOrigin getOrigin(int row, int col) {
        requireLoaded();
        return board.getCell(row, col).getOrigin();
    }

    public boolean isLocked(int row, int col) {
        requireLoaded();
        return board.getCell(row, col).isLocked();
    }

    /** True if the cell breaks a row, column or box rule (requirement 6). */
    public boolean isConflict(int row, int col) {
        requireLoaded();
        return conflicts.contains(board.getCell(row, col));
    }

    public int getConflictCount() {
        return conflicts.size();
    }

    public boolean isSolved() {
        return solved;
    }

    /**
     * True when the player has entered something or used a hint and the
     * puzzle isn't solved: the case where New Game must ask first (requirement 7).
     */
    public boolean hasUnfinishedProgress() {
        if (!isLoaded() || solved) {
            return false;
        }
        if (!hints.isEmpty()) {
            return true;
        }
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                Cell cell = board.getCell(r, c);
                if (cell.getOrigin() == CellOrigin.USER && !cell.isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The player's own entries: a 9×9 array, 0 where there is none. Used when saving. */
    public int[][] getUserEntries() {
        requireLoaded();
        int[][] entries = new int[Board.SIZE][Board.SIZE];
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                Cell cell = board.getCell(r, c);
                if (cell.getOrigin() == CellOrigin.USER) {
                    entries[r][c] = cell.getValue();
                }
            }
        }
        return entries;
    }

    /** The hints used so far, oldest first. */
    public List<Hint> getHints() {
        return List.copyOf(hints);
    }

    public boolean hasSelection() {
        return selectedRow != NO_SELECTION;
    }

    public int getSelectedRow() {
        return selectedRow;
    }

    public int getSelectedCol() {
        return selectedCol;
    }

    public boolean canUndo() {
        return history.canUndo();
    }

    public boolean canRedo() {
        return history.canRedo();
    }

    // ------------------------------------------------------------------
    // Selection (requirement 5)
    // ------------------------------------------------------------------

    /** Selects a cell, for example on a mouse click. */
    public void select(int row, int col) {
        requireLoaded();
        board.getCell(row, col); // validates the indexes
        if (row == selectedRow && col == selectedCol) {
            return;
        }
        selectedRow = row;
        selectedCol = col;
        observers().forEach(o -> o.onSelectionChanged(this));
    }

    /**
     * Moves the selection, for example with the arrow keys. Stops at the board's
     * edges. With nothing selected, selects the top-left cell.
     */
    public void moveSelection(int dRow, int dCol) {
        requireLoaded();
        if (!hasSelection()) {
            select(0, 0);
            return;
        }
        int row = Math.max(0, Math.min(Board.SIZE - 1, selectedRow + dRow));
        int col = Math.max(0, Math.min(Board.SIZE - 1, selectedCol + dCol));
        select(row, col);
    }

    // ------------------------------------------------------------------
    // Player actions
    // ------------------------------------------------------------------

    /**
     * Puts {@code digit} in the selected cell as an undoable move.
     * Ignored (returns false) when nothing is selected, the digit isn't 1–9,
     * the cell is locked, or it already holds that digit.
     * The digit is never checked against the solution.
     */
    public boolean enterDigit(int digit) {
        if (!isLoaded() || !hasSelection() || digit < 1 || digit > Board.SIZE) {
            return false;
        }
        Cell cell = board.getCell(selectedRow, selectedCol);
        if (cell.isLocked() || cell.getValue() == digit) {
            return false;
        }
        runMove(new SetValueCommand(this, selectedRow, selectedCol, digit));
        return true;
    }

    /**
     * Clears the selected cell as an undoable move. Ignored (returns false) when
     * nothing is selected, the cell is locked, or it is already empty.
     */
    public boolean clearCell() {
        if (!isLoaded() || !hasSelection()) {
            return false;
        }
        Cell cell = board.getCell(selectedRow, selectedCol);
        if (cell.isLocked() || cell.isEmpty()) {
            return false;
        }
        runMove(new ClearCellCommand(this, selectedRow, selectedCol));
        return true;
    }

    /** Undoes the last move. Hints stay. Returns false if there is nothing to undo. */
    public boolean undo() {
        Optional<HistoryEntry> entry = history.undo();
        if (entry.isEmpty()) {
            return false;
        }
        restoreMemento(entry.get().before());
        afterBoardChange();
        return true;
    }

    /** Runs the last undone move again. Returns false if there is nothing to redo. */
    public boolean redo() {
        Optional<HistoryEntry> entry = history.redo();
        if (entry.isEmpty()) {
            return false;
        }
        entry.get().command().execute();
        afterBoardChange();
        return true;
    }

    /**
     * Fills the selected empty cell with a hint and locks it. A hint is not a
     * command: it can't be undone, and it clears the redo stack.
     *
     * @return the hint, or empty if nothing is selected or the cell isn't empty
     */
    public Optional<Hint> applyHint() {
        if (!isLoaded() || !hasSelection()) {
            return Optional.empty();
        }
        Optional<Hint> hint = hintProvider.getHint(board, solution, selectedRow, selectedCol);
        hint.ifPresent(h -> {
            placeHint(h);
            hints.add(h);
            history.clearRedo();
            afterBoardChange();
        });
        return hint;
    }

    // ------------------------------------------------------------------
    // Observers
    // ------------------------------------------------------------------

    public void addObserver(GameObserver observer) {
        if (observer == null) {
            throw new IllegalArgumentException("observer must not be null");
        }
        observers.add(observer);
    }

    public void removeObserver(GameObserver observer) {
        observers.remove(observer);
    }

    // ------------------------------------------------------------------
    // Package-private: used by commands, the history and tests
    // ------------------------------------------------------------------

    /**
     * Called by the commands. Sets a player value (0 to clear). A locked cell
     * is left alone: this can only happen when redoing a move onto a cell that
     * has since been hinted, and then the redo simply changes nothing.
     */
    void setValue(int row, int col, int value) {
        Cell cell = board.getCell(row, col);
        if (cell.isLocked()) {
            return;
        }
        cell.setValue(value);
        cell.setOrigin(CellOrigin.USER);
    }

    /** Memento: a snapshot of every cell's value and origin. */
    GameMemento createMemento() {
        int[][] values = new int[Board.SIZE][Board.SIZE];
        CellOrigin[][] origins = new CellOrigin[Board.SIZE][Board.SIZE];
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                Cell cell = board.getCell(r, c);
                values[r][c] = cell.getValue();
                origins[r][c] = cell.getOrigin();
            }
        }
        return new GameMemento(values, origins);
    }

    /** Memento: restores a snapshot, then puts every hint back, locked. */
    void restoreMemento(GameMemento memento) {
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                Cell cell = board.getCell(r, c);
                cell.setValue(memento.value(r, c));
                cell.setOrigin(memento.origin(r, c));
            }
        }
        hints.forEach(this::placeHint);
    }

    int undoCount() {
        return history.undoCount();
    }

    int redoCount() {
        return history.redoCount();
    }

    // ------------------------------------------------------------------
    // Internals
    // ------------------------------------------------------------------

    private void runMove(Command command) {
        history.run(command, createMemento());
        afterBoardChange();
    }

    private void placeHint(Hint hint) {
        Cell cell = board.getCell(hint.row(), hint.col());
        cell.setValue(hint.value());
        cell.setOrigin(CellOrigin.HINT);
    }

    /** Recomputes conflicts and the solved flag, then notifies observers. */
    private void afterBoardChange() {
        boolean wasSolved = solved;
        recompute();
        observers().forEach(o -> o.onBoardChanged(this));
        if (solved && !wasSolved) {
            observers().forEach(o -> o.onGameSolved(this));
        }
    }

    private void recompute() {
        conflicts = checker.findConflicts(board);
        solved = conflicts.isEmpty() && board.emptyCount() == 0;
    }

    /** A copy, so an observer can add or remove observers while being notified. */
    private List<GameObserver> observers() {
        return Collections.unmodifiableList(new ArrayList<>(observers));
    }

    private void requireLoaded() {
        if (!isLoaded()) {
            throw new IllegalStateException("no game is loaded");
        }
    }
}
