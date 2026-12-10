package sudoku.state;

import sudoku.model.Cell;

/** Command: the player clears a cell (Backspace or Delete). */
final class ClearCellCommand implements Command {

    private final GameState receiver;
    private final int row;
    private final int col;

    ClearCellCommand(GameState receiver, int row, int col) {
        this.receiver = receiver;
        this.row = row;
        this.col = col;
    }

    @Override
    public void execute() {
        receiver.setValue(row, col, Cell.EMPTY);
    }

    @Override
    public String toString() {
        return "Clear (" + row + "," + col + ")";
    }
}
