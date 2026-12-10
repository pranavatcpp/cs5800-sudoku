package sudoku.state;

import sudoku.model.Board;
import sudoku.model.CellOrigin;

/**
 * Memento pattern: a snapshot of every cell's value and origin.
 *
 * <p>Only {@link GameState} (the originator) creates and reads mementos; the
 * accessors are package-private, so the rest of the app can't look inside.
 * The arrays are copied in, so a snapshot never changes after it is taken.
 */
public final class GameMemento {

    private final int[][] values;
    private final CellOrigin[][] origins;

    GameMemento(int[][] values, CellOrigin[][] origins) {
        this.values = new int[Board.SIZE][];
        this.origins = new CellOrigin[Board.SIZE][];
        for (int r = 0; r < Board.SIZE; r++) {
            this.values[r] = values[r].clone();
            this.origins[r] = origins[r].clone();
        }
    }

    int value(int row, int col) {
        return values[row][col];
    }

    CellOrigin origin(int row, int col) {
        return origins[row][col];
    }
}
