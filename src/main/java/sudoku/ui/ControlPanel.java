package sudoku.ui;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import sudoku.engine.hint.Hint;
import sudoku.engine.hint.HintProvider;
import sudoku.facade.GameFacade;
import sudoku.model.Difficulty;
import sudoku.state.GameObserver;
import sudoku.state.GameState;
import sudoku.storage.StorageException;

/**
 * The buttons and status line. Starting or resuming a game goes through the
 * {@link GameFacade}; everything else goes straight to {@link GameState}.
 *
 * <p>Starting a game runs the facade's slow half in a background worker and
 * the fast half back on the UI thread (see {@link BackgroundTask}). While that
 * runs, every control and the board are disabled, so two puzzles can never be
 * generated at once and the board can't be edited mid-load.
 */
public final class ControlPanel extends JPanel implements GameObserver {

    private final GameFacade facade;
    private final GameState state;
    private final InputHandler input;
    private final Component board;

    private final JComboBox<Difficulty> difficulty = new JComboBox<>(Difficulty.values());
    private final JButton newGame = new JButton("New Game");
    private final JButton quickGame = new JButton("Quick Game");
    private final JButton save = new JButton("Save");
    private final JButton resume = new JButton("Resume…");
    private final JButton undo = new JButton("Undo");
    private final JButton redo = new JButton("Redo");
    private final JButton hint = new JButton("Hint");
    private final JLabel status = new JLabel(" ");

    private boolean busy;

    public ControlPanel(GameFacade facade, GameState state, InputHandler input, Component board) {
        this.facade = facade;
        this.state = state;
        this.input = input;
        this.board = board;

        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel buttons = new JPanel(new GridLayout(0, 1, 0, 6));
        buttons.add(new JLabel("Difficulty"));
        buttons.add(difficulty);
        buttons.add(newGame);
        buttons.add(quickGame);
        buttons.add(Box.createVerticalStrut(4));
        buttons.add(undo);
        buttons.add(redo);
        buttons.add(hint);
        buttons.add(Box.createVerticalStrut(4));
        buttons.add(save);
        buttons.add(resume);
        buttons.setMaximumSize(new Dimension(170, Integer.MAX_VALUE));
        add(buttons);
        add(Box.createVerticalStrut(12));
        status.setPreferredSize(new Dimension(170, 60));
        add(status);

        // Buttons never take keyboard focus, so typed digits always reach the board.
        for (Component c : new Component[]{difficulty, newGame, quickGame, save, resume, undo, redo, hint}) {
            c.setFocusable(false);
        }

        newGame.addActionListener(e -> onNewGame());
        quickGame.addActionListener(e -> onQuickGame());
        save.addActionListener(e -> onSave());
        resume.addActionListener(e -> onResume());
        undo.addActionListener(e -> state.undo());
        redo.addActionListener(e -> state.redo());
        hint.addActionListener(e -> onHint());

        refresh();
    }

    // ------------------------------------------------------------------
    // Starting and resuming (through the facade)
    // ------------------------------------------------------------------

    public void onNewGame() {
        if (!confirmDiscard()) {
            return;
        }
        Difficulty d = selectedDifficulty();
        runInBackground("Generating a new " + label(d) + " puzzle…",
                () -> facade.createNewPuzzle(d),
                puzzle -> {
                    facade.startGame(puzzle);
                    setStatus("New " + label(d) + " game.");
                });
    }

    public void onQuickGame() {
        if (!confirmDiscard()) {
            return;
        }
        Difficulty d = selectedDifficulty();
        runInBackground("Preparing a quick " + label(d) + " game…",
                () -> facade.createQuickPuzzle(d),
                puzzle -> {
                    facade.startGame(puzzle);
                    setStatus("Quick " + label(d) + " game.");
                });
    }

    private void onResume() {
        List<String> saves;
        try {
            saves = facade.listSaves();
        } catch (StorageException e) {
            showError("Could not list saved games", e);
            return;
        }
        if (saves.isEmpty()) {
            JOptionPane.showMessageDialog(this, "There are no saved games yet.", "Resume",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Object choice = JOptionPane.showInputDialog(this, "Choose a saved game:", "Resume",
                JOptionPane.PLAIN_MESSAGE, null, saves.toArray(), saves.get(0));
        if (choice == null || !confirmDiscard()) {
            return;
        }
        String id = choice.toString();
        runInBackground("Loading " + id + "…",
                () -> facade.loadSave(id),
                saved -> {
                    facade.resumeGame(saved);
                    setStatus("Resumed " + id + ".");
                });
    }

    /** Requirement 7: ask before throwing away unfinished progress. */
    private boolean confirmDiscard() {
        if (!state.hasUnfinishedProgress()) {
            return true;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Your current game isn't finished. Discard your progress?",
                "Discard progress?", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return answer == JOptionPane.YES_OPTION;
    }

    /** Slow half on a background thread, fast half on the UI thread; controls disabled meanwhile. */
    private <T> void runInBackground(String busyMessage, Callable<T> slow, Consumer<T> fast) {
        setBusy(true);
        setStatus(busyMessage);
        BackgroundTask.run(slow, fast,
                error -> {
                    setStatus("Something went wrong; the current game was kept.");
                    showError("Could not start the game", error);
                },
                () -> setBusy(false));
    }

    // ------------------------------------------------------------------
    // In-game actions (straight to Game State)
    // ------------------------------------------------------------------

    private void onSave() {
        try {
            String id = state.save();
            setStatus("Saved as " + id + ".");
        } catch (StorageException | IllegalStateException e) {
            showError("Could not save the game", e);
        }
        board.requestFocusInWindow();
    }

    private void onHint() {
        if (!state.hasSelection()) {
            setStatus("Select an empty cell first, then press Hint.");
            return;
        }
        Optional<Hint> result = state.applyHint();
        if (result.isEmpty()) {
            setStatus("Hints only work on an empty cell.");
        } else {
            Hint h = result.get();
            String source = HintProvider.SOURCE_SOLUTION.equals(h.source())
                    ? "from the solution"
                    : "the only digit missing from its " + h.source();
            setStatus("Hint: " + h.value() + " (" + source + ").");
        }
        board.requestFocusInWindow();
    }

    // ------------------------------------------------------------------
    // Observer: keep buttons and status in step with the game
    // ------------------------------------------------------------------

    @Override
    public void onGameLoaded(GameState s) {
        refresh();
    }

    @Override
    public void onBoardChanged(GameState s) {
        refresh();
    }

    @Override
    public void onGameSolved(GameState s) {
        refresh();
        setStatus("Solved! Well done.");
        JOptionPane.showMessageDialog(this, "You solved the puzzle!", "Solved",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void setBusy(boolean busy) {
        this.busy = busy;
        input.setEnabled(!busy);
        refresh();
    }

    private void refresh() {
        boolean loaded = state.isLoaded();
        difficulty.setEnabled(!busy);
        newGame.setEnabled(!busy);
        quickGame.setEnabled(!busy);
        resume.setEnabled(!busy);
        save.setEnabled(!busy && loaded);
        undo.setEnabled(!busy && state.canUndo());
        redo.setEnabled(!busy && state.canRedo());
        hint.setEnabled(!busy && loaded && !state.isSolved());
    }

    private void setStatus(String text) {
        status.setText("<html>" + text + "</html>");
    }

    private void showError(String title, Throwable error) {
        String message = error.getMessage() == null ? error.toString() : error.getMessage();
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    private Difficulty selectedDifficulty() {
        return (Difficulty) difficulty.getSelectedItem();
    }

    private static String label(Difficulty d) {
        return d.name().charAt(0) + d.name().substring(1).toLowerCase();
    }
}
