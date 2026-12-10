# Design Patterns

This document lists the design patterns used in the Sudoku application, says where each one sits in the [architecture](architecture.md), and explains how they work together. The requirements and use cases are in [CLAUDE.md](CLAUDE.md).

Class names in this document are provisional. The internal design of the Puzzle Engine has not been decided yet.

## Summary

| Category | Pattern | Purpose | Component |
|---|---|---|---|
| Creational | Prototype | Copy a pre-built grid for a quick game | Puzzle Engine |
| Structural | Facade | One entry point for a new game, a quick game, or a resumed game | Between the Front-end and the rest of the app |
| Behavioral | Template Method | Fixed steps for making a puzzle, shared by new and quick games | Puzzle Engine |
| Behavioral | Observer | Tell the Front-end when the game changes | Game State → Front-end |
| Behavioral | Memento | Snapshots of the game state, kept in the order they were taken | Game State |
| Behavioral | Command | Run moves, and undo or redo them | Game State |
| Behavioral | Strategy | Choose which hint algorithm to use | Puzzle Engine |
| Behavioral | Iterator | Walk through rows, columns, and 3×3 boxes | Shared Board model |

---

## Creational

### Prototype: Quick game from a pre-built grid

**Purpose:** start a game right away, without waiting for a full grid to be generated (use case 4).

**How it applies:** the completed board stored in Storage is the prototype. For a quick game, `PrototypePuzzleCreator` copies it, and the shared `PuzzleCreator` steps then remove values from the copy. The grid class provides its own `copy()` method, so cloning belongs to the object itself.

**Implementation note:** the clone must be a **deep copy**. In Java, `int[][].clone()` copies only the outer array, so the copy shares its rows with the original. Removing values from that copy would also remove them from the stored board.

---

## Structural

### Facade: Starting and resuming games

**Purpose:** give the Front-end one simple entry point for the three ways a game can start.

**How it applies:** `GameFacade` exposes each way to start a game in two halves. The slow half can run on a background thread, so generating a puzzle never freezes the window:

| Start | Slow half (background thread) | Fast half (Swing's UI thread) |
|---|---|---|
| New game | `createNewPuzzle(difficulty)`, using `ScratchPuzzleCreator` | `startGame(puzzle)` loads it into Game State |
| Quick game | `createQuickPuzzle(difficulty)`, using `PrototypePuzzleCreator` | `startGame(puzzle)` |
| Resume | `loadSave(id)` reads the saved game from Storage | `resumeGame(savedGame)` restores it in Game State |

The slow half never touches Game State or Swing. Only the fast half loads Game State, so observers are always notified on the UI thread.

Behind the facade are the puzzle creators, Storage, and Game State. The facade only handles *starting* a game. In-game actions (moves, undo, redo, save) go straight from the Front-end to Game State.

Before starting a new game or a quick game, the Front-end asks Game State whether there is unfinished progress. If there is, it asks the user to confirm before throwing that progress away (requirement 7).

---

## Behavioral

### Template Method: Making a puzzle

**Purpose:** a new game and a quick game make a puzzle the same way. The only difference is where the full board comes from, so the shared steps are written once.

**How it applies:** an abstract `PuzzleCreator` class defines the steps in a `final` method:

```java
public final Puzzle create(Difficulty difficulty) {
    Board full = obtainCompleteGrid();             // the step that differs
    Board start = removeValues(full, difficulty);  // shared: keeps exactly one solution (requirement 1)
    return new Puzzle(full, start, difficulty);    // shared: the playable puzzle
}

protected abstract Board obtainCompleteGrid();
```

`removeValues` works on a copy of the full board. It takes values out one at a time, and after each removal it checks that the puzzle still has exactly one solution. If it doesn't, the value is put back.

Two subclasses each fill in the one step that differs:

| Subclass | `obtainCompleteGrid()` | Used for |
|---|---|---|
| `ScratchPuzzleCreator` | Gets a new board from `BoardGenerator` | New game |
| `PrototypePuzzleCreator` | Copies the stored board (Prototype) | Quick game |

`BoardGenerator` is a separate class. It **only** creates a fully filled, valid board. Removing values belongs to `PuzzleCreator`, so the generator knows nothing about puzzles or difficulty.

Because of this:
- both kinds of game check for a single solution, and the check can't be skipped
- difficulty is applied the same way to both (see [architecture.md](architecture.md#difficulty))
- the order of the steps is fixed in one place

### Observer: Keeping the Front-end up to date

**Purpose:** the Front-end has no game state of its own, so it needs to know when to redraw.

**How it applies:** Game State is the *subject*. Front-end components register as *observers* through a `GameObserver` interface, and Game State notifies them when something happens:

| Event | When | What the Front-end does |
|---|---|---|
| `boardChanged` | After a move, undo, or redo | Redraws the cells and conflict highlights (requirement 6) |
| `selectionChanged` | The selected cell moves | Moves the highlight (requirement 5) |
| `gameLoaded` | A game starts or is resumed | Redraws the whole board |
| `gameSolved` | The board is solved (requirement 2) | Shows that the puzzle is complete |

Game State never refers to specific UI classes. It only knows the `GameObserver` interface, so the UI can change without touching the game logic.

### Command and Memento: Moves, undo, and redo

These two patterns work as a pair. There is **one** history, not two separate ways to undo.

**Command:** every move the user makes is a `Command` object with an `execute()` method. Entering a digit and clearing a cell are both commands.

**Memento:** a `GameMemento` is a snapshot of the game state: the values in every cell, and which cells are givens. A snapshot is taken when the game starts and after every move, and the snapshots are kept in the order they were taken. Only Game State can create or read a memento.

**How they fit together** (the original *Design Patterns* book describes this pairing):

- `CommandHistory` is the caretaker that holds the snapshots. It keeps an undo stack and a redo stack. Each command is stored with the snapshot from just before it ran: the one taken after the previous move, or the starting snapshot for the first move.
- **Running a move:** the command runs, a new snapshot is taken, the command goes on the undo stack, and the redo stack is cleared.
- **Undo:** take the last command off the undo stack, restore the snapshot from before it, and put the command on the redo stack.
- **Redo:** take the command off the redo stack, run it again, and put it back on the undo stack.
- The starting snapshot means even the first move can be undone.
- After a move, an undo, or a redo, Game State notifies observers with `boardChanged`.

A full board is only 81 cells, so taking a snapshot after every move costs very little.

**Hints and the history:** hints are locked and can't be undone, so they are kept out of the history:
- Game State keeps its own list of hinted cells. After restoring any snapshot, it puts every hinted cell back, locked. This means undoing past the point where a hint was used never removes it.
- Applying a hint clears the redo stack. Otherwise, redo could replay an older move onto the now-locked cell.
- Commands that target a locked cell (a given or a hinted cell) are rejected.

### Strategy: Hints

**Purpose:** work out the answer for the cell the player wants a hint on, using interchangeable algorithms.

**What a hint does:**
- It applies only to the **selected cell, and only if that cell is empty**.
- It fills in the cell's value and **locks** it, so the cell behaves like an original clue.
- Once applied, the cell can't be edited, and the hint can't be undone.

**How it applies:** a `HintStrategy` interface has one implementation per unit. Each one works out the answer from the unit that contains the selected cell:

- `RowHintStrategy`: the digits not yet in the cell's row
- `ColumnHintStrategy`: the digits not yet in the cell's column
- `BoxHintStrategy`: the digits not yet in the cell's 3×3 box

A strategy gives an answer only when exactly one digit is left. `HintProvider` holds the strategies and tries them in order: row, then column, then box. The player only presses Hint.

**Checked against the unique solution:** an answer from a strategy is accepted only if it matches the puzzle's solution. Wrong user entries elsewhere could otherwise lead a strategy to a wrong digit. If no strategy finds a matching answer, the hint falls back to the solution's value. This fallback is proposed, and will be confirmed when it is built.

Hint strategies are puzzle logic, so they live in the Puzzle Engine. Each one uses the matching board iterator. New strategies can be added without changing the code that calls them.

**A hint is not a Command.** Game State writes the value directly and marks the cell as hinted. See how undo keeps hinted cells in [Command and Memento](#command-and-memento-moves-undo-and-redo).

### Iterator: Rows, columns, and boxes

**Purpose:** give every part of the app one consistent way to walk through the board.

**How it applies:** the shared `Board` model provides three iterators. Each one returns the 9 cells of a row, column, or box:

- `RowIterator`
- `ColumnIterator`
- `BoxIterator`

In Java they implement `Iterator<Cell>`, and the board hands them out as `Iterable<Cell>`, so you can write `for (Cell c : board.row(i))`.

**Used by:**
- the Checker, to find conflicts and recognize a solved board (requirements 2 and 6)
- the hint strategies
- the puzzle creators, when checking that a puzzle has exactly one solution
- Game State and the Front-end, wherever they need to walk through a row, column, or box

The iterators live on the shared Board model rather than in the Puzzle Engine. They only *walk through* cells and don't apply any Sudoku rules, so all puzzle logic still stays in the Engine.

---

## How the patterns connect

```
Front-end ◄── GameObserver notifications (Observer) ── Game State
   │
   ├── GameFacade (Facade) ── create / load (background), start / resume (UI thread)
   │      │
   │      ├── PuzzleCreator (Template Method)
   │      │      ├── ScratchPuzzleCreator ───── new game
   │      │      └── PrototypePuzzleCreator ─── quick game (Prototype)
   │      ├── Storage
   │      └── Game State
   │
   └── Game State ── moves, undo, redo, save
          ├── Command + CommandHistory
          ├── GameMemento (Memento)
          └── Storage (save)

Puzzle Engine ── Checker, HintStrategy (Strategy)
Board model ── Row / Column / Box iterators (Iterator), used everywhere
```
