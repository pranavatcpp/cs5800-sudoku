package sudoku.engine;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Arrays;
import java.util.Random;
import org.junit.jupiter.api.Test;
import sudoku.model.Board;
import sudoku.model.CellOrigin;

class BoardGeneratorTest {

    private final SudokuChecker checker = new SudokuChecker();

    @Test
    void generatedBoardIsFullAndValid() {
        Board board = new BoardGenerator(new Random(42)).generate();
        assertEquals(0, board.emptyCount());
        assertTrue(checker.isSolved(board));
    }

    @Test
    void manyGeneratedBoardsAreAllValid() {
        BoardGenerator generator = new BoardGenerator(new Random(7));
        for (int i = 0; i < 50; i++) {
            assertTrue(checker.isSolved(generator.generate()), "board " + i);
        }
    }

    @Test
    void everyCellOfTheGeneratedBoardIsGiven() {
        Board board = new BoardGenerator(new Random(1)).generate();
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                assertEquals(CellOrigin.GIVEN, board.getCell(r, c).getOrigin());
            }
        }
    }

    @Test
    void sameSeedGivesTheSameBoard() {
        Board a = new BoardGenerator(new Random(123)).generate();
        Board b = new BoardGenerator(new Random(123)).generate();
        assertArrayEquals(a.toValues(), b.toValues());
    }

    @Test
    void differentSeedsGiveDifferentBoards() {
        Board a = new BoardGenerator(new Random(1)).generate();
        Board b = new BoardGenerator(new Random(2)).generate();
        assertFalse(Arrays.deepEquals(a.toValues(), b.toValues()));
    }

    @Test
    void consecutiveBoardsFromOneGeneratorDiffer() {
        BoardGenerator generator = new BoardGenerator(new Random(99));
        assertFalse(Arrays.deepEquals(generator.generate().toValues(), generator.generate().toValues()));
    }

    @Test
    void generationIsFast() {
        BoardGenerator generator = new BoardGenerator(new Random(5));
        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
            for (int i = 0; i < 100; i++) {
                generator.generate();
            }
        });
    }

    @Test
    void nullRandomIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new BoardGenerator(null));
    }
}
