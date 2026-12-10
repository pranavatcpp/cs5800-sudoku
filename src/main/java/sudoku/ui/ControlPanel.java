package sudoku.ui;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.List;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import sudoku.controller.GameController;
import sudoku.controller.GameView;
import sudoku.model.Difficulty;
import sudoku.state.GameObserver;
import sudoku.state.GameState;

/**
 * The buttons, dialogs and status line. It holds no workflow logic: each
 * button calls the {@link GameController}, and the controller talks back
 * through {@link GameView} (dialogs, status, busy). As a {@link GameObserver}
 * it keeps the buttons enabled or disabled to match the game.
 */
public final class ControlPanel extends JPanel implements GameObserver, GameView {

    private final GameState state;
    private final InputHandler input;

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

    /** Registers itself as the controller's view. */
    public ControlPanel(GameController controller, GameState state, InputHandler input, Component board) {
        this.state = state;
        this.input = input;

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

        newGame.addActionListener(e -> controller.newGame(selectedDifficulty()));
        quickGame.addActionListener(e -> controller.quickGame(selectedDifficulty()));
        resume.addActionListener(e -> controller.resume());
        save.addActionListener(e -> {
            controller.save();
            board.requestFocusInWindow();
        });
        undo.addActionListener(e -> controller.undo());
        redo.addActionListener(e -> controller.redo());
        hint.addActionListener(e -> {
            controller.hint();
            board.requestFocusInWindow();
        });

        controller.setView(this);
        refresh();
    }

    /** The difficulty currently picked in the drop-down. */
    public Difficulty selectedDifficulty() {
        return (Difficulty) difficulty.getSelectedItem();
    }

    // ------------------------------------------------------------------
    // GameView: how the controller talks to the player
    // ------------------------------------------------------------------

    @Override
    public boolean confirmDiscard() {
        int answer = JOptionPane.showConfirmDialog(this,
                "Your current game isn't finished. Discard your progress?",
                "Discard progress?", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return answer == JOptionPane.YES_OPTION;
    }

    @Override
    public Optional<String> chooseSave(List<String> saveIds) {
        Object choice = JOptionPane.showInputDialog(this, "Choose a saved game:", "Resume",
                JOptionPane.PLAIN_MESSAGE, null, saveIds.toArray(), saveIds.get(0));
        return Optional.ofNullable(choice).map(Object::toString);
    }

    @Override
    public void showStatus(String message) {
        status.setText("<html>" + message + "</html>");
    }

    @Override
    public void showMessage(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    @Override
    public void showError(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    @Override
    public void setBusy(boolean busy) {
        this.busy = busy;
        input.setEnabled(!busy);
        refresh();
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
        showStatus("Solved! Well done.");
        showMessage("Solved", "You solved the puzzle!");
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
}
