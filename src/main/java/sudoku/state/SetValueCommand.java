package sudoku.state;

/** Command: the player puts a digit 1–9 in a cell. */
final class SetValueCommand implements Command {

    private final GameState receiver;
    private final int row;
    private final int col;
    private final int value;

    SetValueCommand(GameState receiver, int row, int col, int value) {
        this.receiver = receiver;
        this.row = row;
        this.col = col;
        this.value = value;
    }

    @Override
    public void execute() {
        receiver.setValue(row, col, value);
    }

    @Override
    public String toString() {
        return "Set (" + row + "," + col + ") = " + value;
    }
}
