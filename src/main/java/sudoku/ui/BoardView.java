package sudoku.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JPanel;
import sudoku.model.Board;
import sudoku.model.CellOrigin;
import sudoku.state.GameObserver;
import sudoku.state.GameState;

/**
 * Draws the 9×9 board. An Observer of {@link GameState}: it never holds game
 * data of its own, it just repaints whenever Game State says something changed.
 *
 * <ul>
 *   <li>Givens: bold black. Hints: bold green. Both are locked clues.</li>
 *   <li>Player entries: regular blue.</li>
 *   <li>Conflicts (requirement 6): red digit on a pink background.</li>
 *   <li>Selected cell: yellow; its row, column and box: light blue.</li>
 * </ul>
 */
public final class BoardView extends JPanel implements GameObserver {

    private static final int CELL = 58;
    private static final Color GIVEN = new Color(0x1A1A1A);
    private static final Color HINT = new Color(0x1B7F3B);
    private static final Color USER = new Color(0x1F5FBF);
    private static final Color CONFLICT_TEXT = new Color(0xC62828);
    private static final Color CONFLICT_BG = new Color(0xFFDADA);
    private static final Color SELECTED_BG = new Color(0xFFF2A8);
    private static final Color PEER_BG = new Color(0xE8F0FB);
    private static final Color THIN_LINE = new Color(0xB0B0B0);

    private final GameState state;

    public BoardView(GameState state, InputHandler input) {
        this.state = state;
        setPreferredSize(new Dimension(CELL * Board.SIZE + 2, CELL * Board.SIZE + 2));
        setBackground(Color.WHITE);
        setFocusable(true);
        addKeyListener(input);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                int size = cellSize();
                input.handleCellClick(e.getY() / size, e.getX() / size);
            }
        });
    }

    private int cellSize() {
        return Math.max(1, (Math.min(getWidth(), getHeight()) - 2) / Board.SIZE);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int size = cellSize();
        if (state.isLoaded()) {
            paintCells(g2, size);
        }
        paintGrid(g2, size);
        g2.dispose();
    }

    private void paintCells(Graphics2D g2, int size) {
        Font regular = new Font(Font.SANS_SERIF, Font.PLAIN, size / 2);
        Font bold = regular.deriveFont(Font.BOLD);
        int selRow = state.getSelectedRow();
        int selCol = state.getSelectedCol();

        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                int x = c * size + 1;
                int y = r * size + 1;
                boolean conflict = state.isConflict(r, c);

                Color background = Color.WHITE;
                if (state.hasSelection() && isPeer(r, c, selRow, selCol)) {
                    background = PEER_BG;
                }
                if (conflict) {
                    background = CONFLICT_BG;
                }
                if (r == selRow && c == selCol) {
                    background = SELECTED_BG;
                }
                g2.setColor(background);
                g2.fillRect(x, y, size, size);

                int value = state.getValue(r, c);
                if (value == 0) {
                    continue;
                }
                CellOrigin origin = state.getOrigin(r, c);
                g2.setFont(origin == CellOrigin.USER ? regular : bold);
                g2.setColor(conflict ? CONFLICT_TEXT
                        : origin == CellOrigin.GIVEN ? GIVEN
                        : origin == CellOrigin.HINT ? HINT
                        : USER);
                String text = String.valueOf(value);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(text, x + (size - fm.stringWidth(text)) / 2,
                        y + (size - fm.getHeight()) / 2 + fm.getAscent());
            }
        }
    }

    private static boolean isPeer(int r, int c, int selRow, int selCol) {
        return r == selRow || c == selCol || Board.boxIndexOf(r, c) == Board.boxIndexOf(selRow, selCol);
    }

    private void paintGrid(Graphics2D g2, int size) {
        int end = size * Board.SIZE + 1;
        for (int i = 0; i <= Board.SIZE; i++) {
            int p = i * size + 1;
            boolean thick = i % Board.BOX_SIZE == 0;
            g2.setColor(thick ? Color.BLACK : THIN_LINE);
            g2.setStroke(new BasicStroke(thick ? 2.5f : 1f));
            g2.drawLine(p, 1, p, end);
            g2.drawLine(1, p, end, p);
        }
    }

    // ---- GameObserver: every change just means "draw again" ----

    @Override
    public void onGameLoaded(GameState s) {
        repaint();
        requestFocusInWindow();
    }

    @Override
    public void onBoardChanged(GameState s) {
        repaint();
    }

    @Override
    public void onSelectionChanged(GameState s) {
        repaint();
    }

    @Override
    public void onGameSolved(GameState s) {
        repaint();
    }
}
