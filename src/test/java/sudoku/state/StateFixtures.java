package sudoku.state;

import java.util.ArrayList;
import java.util.List;
import sudoku.model.Board;
import sudoku.model.CellOrigin;
import sudoku.model.Difficulty;
import sudoku.model.Puzzle;
import sudoku.model.TestBoards;

/** Shared setup for the Game State tests. */
final class StateFixtures {

    private StateFixtures() {
    }

    /**
     * The well-known puzzle. Row 0 is {@code 5 3 . . 7 . . . .};
     * its solution row is {@code 5 3 4 6 7 8 9 1 2}.
     */
    static Puzzle puzzle() {
        return new Puzzle(TestBoards.solved(), Board.fromGivens(TestBoards.UNIQUE_PUZZLE), Difficulty.EASY);
    }

    static GameState loadedGame() {
        GameState state = new GameState();
        state.load(puzzle());
        return state;
    }

    /** Selects (row, col) and enters {@code digit}. */
    static boolean enter(GameState state, int row, int col, int digit) {
        state.select(row, col);
        return state.enterDigit(digit);
    }

    /** Every cell's value, for comparing whole boards. */
    static int[][] values(GameState state) {
        return state.getBoard().toValues();
    }

    /** Every cell's origin, for comparing whole boards. */
    static CellOrigin[][] origins(GameState state) {
        CellOrigin[][] origins = new CellOrigin[9][9];
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                origins[r][c] = state.getOrigin(r, c);
            }
        }
        return origins;
    }

    /** An observer that records the name of every event it receives. */
    static final class RecordingObserver implements GameObserver {
        final List<String> events = new ArrayList<>();

        @Override
        public void onGameLoaded(GameState state) {
            events.add("loaded");
        }

        @Override
        public void onBoardChanged(GameState state) {
            events.add("board");
        }

        @Override
        public void onSelectionChanged(GameState state) {
            events.add("selection");
        }

        @Override
        public void onGameSolved(GameState state) {
            events.add("solved");
        }
    }
}
