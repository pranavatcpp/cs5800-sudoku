package sudoku;

import java.awt.BorderLayout;
import java.nio.file.Path;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import sudoku.controller.GameController;
import sudoku.facade.GameFacade;
import sudoku.model.Difficulty;
import sudoku.state.GameState;
import sudoku.storage.GameStorage;
import sudoku.storage.StorageException;
import sudoku.ui.BackgroundTask;
import sudoku.ui.BoardView;
import sudoku.ui.ControlPanel;
import sudoku.ui.InputHandler;

/**
 * Entry point. Builds every part, wires the observers, and opens the window.
 *
 * <p>Data lives in {@code ./data} (run from the project folder), or in the
 * folder given by the {@code sudoku.data} system property.
 */
public final class SudokuApp {

    private SudokuApp() {
    }

    public static void main(String[] args) {
        // Swing must be created on the UI (event dispatch) thread.
        SwingUtilities.invokeLater(SudokuApp::createAndShow);
    }

    private static void createAndShow() {
        Path dataDir = Path.of(System.getProperty("sudoku.data", "data"));
        GameStorage storage = new GameStorage(dataDir);
        GameState state = new GameState();

        GameFacade facade;
        try {
            facade = GameFacade.create(state, storage);
        } catch (StorageException e) {
            JOptionPane.showMessageDialog(null,
                    "Could not load the quick-game board from " + dataDir.toAbsolutePath()
                            + ".\nRun the app from the project folder.\n\n" + e.getMessage(),
                    "Sudoku", JOptionPane.ERROR_MESSAGE);
            return;
        }

        InputHandler input = new InputHandler(state);
        BoardView board = new BoardView(state, input);
        GameController controller = new GameController(facade, state, BackgroundTask::run);
        ControlPanel controls = new ControlPanel(controller, state, input, board);
        state.addObserver(board);
        state.addObserver(controls);

        JFrame frame = new JFrame("Sudoku");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());
        frame.add(board, BorderLayout.CENTER);
        frame.add(controls, BorderLayout.EAST);
        frame.pack();
        frame.setMinimumSize(frame.getSize());
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        // Open straight into a game: a quick Easy game is instant.
        controller.quickGame(Difficulty.EASY);
    }
}
