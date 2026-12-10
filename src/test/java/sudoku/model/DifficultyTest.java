package sudoku.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DifficultyTest {

    @Test
    void emptyCellCountsMatchTheAgreedPercentages() {
        assertEquals(45, Difficulty.EASY.emptyCells());   // 55% of 81
        assertEquals(52, Difficulty.MEDIUM.emptyCells()); // 64% of 81
        assertEquals(59, Difficulty.HARD.emptyCells());   // 73% of 81
    }

    @Test
    void hardLeavesAtLeastSeventeenGivens() {
        // 17 is the minimum number of givens for a unique solution.
        assertEquals(22, 81 - Difficulty.HARD.emptyCells());
    }
}
