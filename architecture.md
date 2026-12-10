# Architecture

High-level architecture for the Sudoku application. The requirements and use cases are in [CLAUDE.md](CLAUDE.md), and the design patterns are in [design-patterns.md](design-patterns.md).

## Overview

```
          User
           ⇅
   ┌──────────────────┐
   │    Front-end     │  draws the board, captures input
   └──────────────────┘
      │       │     ▲
      │start /│     │ notifications (Observer)
      │resume │     │
      ▼       │     │
   ┌────────────┐   │
   │ GameFacade │   │   (Facade)
   └────────────┘   │
      │      │   moves, undo/redo, save
      │      ▼      │
      │   ┌──────────────────┐        ┌─────────────────┐
      │   │   Game State     │ ⇄⇄⇄⇄⇄⇄ │ Storage (JSON)  │
      │   │  Command         │        │  - grids        │
      │   │  Memento         │        │  - saved games  │
      │   └──────────────────┘        └─────────────────┘
      ▼            ⇅                           ▲
   ┌───────────────────────────────┐           │
   │         Puzzle Engine         │           │
   │  PuzzleCreator (Template      │           │
   │    Method)                    │           │
   │   ├ ScratchPuzzleCreator      │           │
   │   └ PrototypePuzzleCreator ───┼───────────┘
   │       (Prototype)             │
   │  Checker                      │
   │  HintStrategy (Strategy)      │
   └───────────────────────────────┘

   Board model: cells + Row/Column/Box iterators (Iterator), shared by all components
```

- **Language:** Java for every component.
- **Storage:** JSON files kept inside the repository. No database server.

## Components

### Front-end
- Draws the grid, the selected cell, and highlighted conflicts.
- Captures input:
  - clicks and arrow keys select a cell
  - digits 1–9 enter a value
  - Backspace/Delete clear a value
  - every other key is ignored
- Has no Sudoku logic and no game state of its own.
- Calls the **GameFacade** to start a new game, start a quick game, or resume a saved game.
- Sends in-game actions (moves, undo, redo, save) straight to **Game State**.
- Registers as an observer of Game State and redraws when it is notified.
- Before starting a new game or a quick game, asks Game State whether there is unfinished progress. If there is, it asks the user to confirm before throwing that progress away (requirement 7).
- **Keeps slow work off Swing's UI thread.** Generating a puzzle and loading a save run in a background `SwingWorker`, so the window never freezes. The result is handed back to the UI thread, which loads it into Game State. Game State and Swing components are only ever touched on the UI thread. While the worker runs, the game controls and board input are disabled, and "Generating…" is shown.
- UI toolkit: Swing.
- **Patterns:** Observer (as an observer).

### GameFacade
- The single entry point for starting or resuming a game. Each way to start is split in two:
  - **Slow half**, run on a background thread: `createNewPuzzle(difficulty)`, `createQuickPuzzle(difficulty)`, and `loadSave(id)`. None of these touch Game State.
  - **Fast half**, run on Swing's UI thread: `startGame(puzzle)` and `resumeGame(savedGame)`, which load Game State.
- Coordinates the puzzle creators, Storage, and Game State, so the Front-end doesn't need to know how a puzzle is made or loaded.
- **Patterns:** Facade.

### Game State
- Holds the current game:
  - the original puzzle, including the given cells the user can't change
  - the values the user has entered
  - the hinted cells, which are locked like givens and kept outside the undo history
  - the selected cell
  - whether there is unfinished progress
- Runs every move as a Command and keeps the undo/redo history.
- Notifies observers when the board, the selection, or the game status changes.
- Connects directly to Storage to save games. The Puzzle Engine plays no part in saving or loading.
- Calls the Puzzle Engine whenever a Sudoku rule has to be applied: finding conflicts and checking whether the board is solved.
- **Patterns:** Command (moves), Memento (snapshots for undo), Observer (as the subject).

### Puzzle Engine
- **All logic related to the puzzle lives here, and nowhere else.**
- **Board generator:** `BoardGenerator` only creates a fully filled, valid 9×9 board. It doesn't remove any values and knows nothing about difficulty.
- **Puzzle creators:** an abstract `PuzzleCreator` defines the fixed steps:
  1. get a full, valid board
  2. remove values for the difficulty, keeping exactly one solution after every removal (requirement 1)
  3. return the playable `Puzzle`

  Only step 1 differs between the two subclasses:
  - `ScratchPuzzleCreator` gets a new board from `BoardGenerator`, for a new game.
  - `PrototypePuzzleCreator` deep-copies the pre-built board from Storage, for a quick game.
- **Checker:** finds cells that break the Sudoku rules (requirement 6), and recognizes a solved board, where every cell holds a digit 1–9 and no row, column, or 3×3 box has a duplicate (requirement 2).
- **Hint strategies:** row, column, and box strategies, tried in that order. Each one works out the value for the selected empty cell from its unit, and the answer is checked against the puzzle's unique solution.
- Internal algorithms are not decided yet. This includes how cells are chosen for erasing and how the single-solution check works.
- **Patterns:** Template Method, Prototype, Strategy.

### Board model
- The 9×9 grid of cells, shared by the Front-end, Game State, and the Puzzle Engine.
- Provides row, column, and box iterators, so every component walks through the board the same way.
- The iterators only *walk through* cells and don't apply any Sudoku rules, so all puzzle logic still stays in the Engine.
- **Patterns:** Iterator.

### Storage
JSON files in the repository. They hold two things:

1. **Completed grids.** Fully solved 9×9 grids that puzzles are made from. They come from two sources:
   - boards that `BoardGenerator` creates for new games
   - grids that ship with the repository. One complete game is pre-built, and it is the prototype for quick games.
2. **Saved games.** Each save records the original puzzle and the user's entries (requirement 8), and is named by the date and time it was saved.

The exact file layout and JSON format are not decided yet.

## Difficulty

Difficulty is the share of the 81 cells that are left empty. The remove-values step of `PuzzleCreator` applies it, so new games and quick games use exactly the same rule.

| Level  | Empty cells | Empty / 81 | Givens |
|--------|-------------|------------|--------|
| Easy   | 55%         | 45         | 36     |
| Medium | 64%         | 52         | 29     |
| Hard   | 73%         | 59         | 22     |

These values follow what is typical for standard 9×9 puzzles. Most have 55% to 73% of their cells empty, which leaves 22 to 36 givens, and the average is around 63–65% empty. Easy and Hard sit at the two ends of that range, and Medium sits at the average.

> **Note for Hard:** 22 givens is well above the 17-given minimum for a unique solution, so Hard can always meet requirement 1. Removing values at random doesn't always get that low while keeping a single solution, though, so `PuzzleCreator` may need several attempts to reach 59 empty cells.

## Main flows

- **New game:**
  1. If there is unfinished progress, the Front-end asks the user to confirm.
  2. The Front-end disables the game controls, shows "Generating…", and starts a background worker.
  3. **On the background thread:** `GameFacade.createNewPuzzle(difficulty)` runs. `ScratchPuzzleCreator` gets a full, valid board from `BoardGenerator`, and the shared `PuzzleCreator` steps remove values while keeping exactly one solution. The result is the playable puzzle.
  4. **Back on the UI thread:** `GameFacade.startGame(puzzle)` loads the puzzle into Game State and takes a starting snapshot.
  5. Observers are notified with `gameLoaded`, and the controls are re-enabled.
- **Quick game:** the same as a new game, except the background step is `GameFacade.createQuickPuzzle(difficulty)`, where `PrototypePuzzleCreator` deep-copies the pre-built board instead of generating one.
- **Resume:** on the background thread, `GameFacade.loadSave(id)` reads the saved game from Storage. Back on the UI thread, `GameFacade.resumeGame(savedGame)` restores the givens, the user's entries, and the hinted cells (still locked) in Game State. Observers are notified with `gameLoaded`.
- **Enter or clear a value:**
  1. The Front-end sends the key to Game State.
  2. Game State rejects any change to a locked cell, meaning a given or a hinted cell.
  3. Otherwise it runs the move as a **Command** and then takes a **Memento** snapshot.
  4. Game State asks the Puzzle Engine for conflicts and whether the board is solved.
  5. Observers are notified with `boardChanged`, and with `gameSolved` if the board is now solved.
- **Undo:** Game State restores the snapshot from before the last command, then puts every hinted cell back, locked. It moves that command to the redo stack and notifies `boardChanged`.
- **Redo:** Game State runs the command again, moves it back to the undo stack, and notifies `boardChanged`. Any new move clears the redo stack.
- **Save:** Game State writes the original puzzle, the user's entries, and the hinted cells to Storage, stamped with the date and time. Hinted cells are stored separately from the original puzzle.
- **Hint:**
  1. The player selects an empty cell and presses Hint. If the cell isn't empty, no hint is given.
  2. The Puzzle Engine tries the row, column, and box **hint strategies** in order, and accepts the first answer that matches the unique solution. If none does, it falls back to the solution's value (proposed).
  3. Game State writes the value directly, without a Command, and locks the cell like a given.
  4. The redo stack is cleared, and observers are notified with `boardChanged`. The hint can't be undone.

## Decisions

| Decision | Status |
|---|---|
| Java for all components | Decided |
| JSON files in the repo for storage (no MySQL) | Decided |
| A Game State layer that connects directly to Storage | Decided |
| All puzzle logic stays in the Puzzle Engine | Decided |
| Puzzles are made by erasing cells from completed grids | Decided |
| Completed grids are both generated and pre-built, with one pre-built game | Decided |
| Difficulty is measured by the share of empty cells: Easy 55%, Medium 64%, Hard 73% | Decided |
| Design patterns (see [design-patterns.md](design-patterns.md)) | Decided |
| GameFacade is the entry point for new, quick, and resumed games | Decided |
| Puzzle creation follows one Template Method, with separate scratch and prototype subclasses | Decided |
| Undo/redo uses Command plus Memento, with a single history | Decided |
| Game State notifies the Front-end through Observer | Decided |
| A shared Board model with row, column, and box iterators | Decided |
| Saves are named by date and time | Partly decided (how save slots work is still open) |
| Hints fill the selected empty cell, are worked out by row, column, and box strategies (tried in that order) and checked against the solution, and lock the cell. They can't be undone, and they stay through undo, redo, and save/resume | Decided (whether to fall back to the solution's value is proposed) |
| Puzzle Engine internals | Partly decided (patterns set; algorithms open) |
| Front-end UI toolkit: Swing | Decided |
| Puzzle generation and save loading run off Swing's UI thread; Game State and Swing are only touched on the UI thread | Decided |
| Storage file layout and JSON format | Open |
