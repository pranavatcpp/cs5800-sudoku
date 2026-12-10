package sudoku.state;

/** One move in the history: the command, and the snapshot taken just before it ran. */
record HistoryEntry(Command command, GameMemento before) {
}
