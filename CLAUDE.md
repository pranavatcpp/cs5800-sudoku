# CLAUDE.md

## Project context

Sudoku is a logic-based number-placement puzzle played on a 9×9 grid divided into nine 3×3 boxes. The goal is to fill every square with a digit from 1 to 9 so each number appears only once per row, column, and 3×3 box. Even though it uses numbers, it relies on logic rather than math.

## Requirements

1. Generate a standard 9×9 Sudoku puzzle from scratch with exactly one valid solution.
2. Recognize the puzzle as solved only when all cells contain digits 1–9 without duplicates in any row, column, or 3×3 box.
3. Accept keyboard digits 1–9 as cell values; allow Backspace/Delete to clear entries and ignore invalid characters.
4. Prevent users from modifying the original puzzle values.
5. Allow users to select cells by clicking or using arrow keys.
6. Highlight entries that conflict with Sudoku rules.
7. Allow users to start a new game, requesting confirmation before discarding unfinished progress.
8. Save and resume the current game, preserving the original puzzle and user-entered values.

## Use cases

1. **Start a new game:** Generate a fresh Sudoku puzzle.
2. **Request a hint:** Receive assistance when stuck.
3. **Choose difficulty:** Select an easier or harder puzzle before starting.
4. **Start a quick game:** Play a stored puzzle without waiting for generation.
5. **Undo or redo a move:** Reverse an action or reapply an undone action.
6. **Save and resume:** Save progress and continue later.
