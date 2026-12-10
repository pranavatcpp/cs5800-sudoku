# Design Patterns

This document lists the design patterns used in the Sudoku application, says where each one sits in the [architecture](architecture.md), and explains how they work together. The requirements and use cases are in [CLAUDE.md](CLAUDE.md).

Every pattern below is implemented. The [Where each pattern lives in the code](#where-each-pattern-lives-in-the-code) table lists the source files for each one.

## Summary

| Category | Pattern | Purpose | Component |
|---|---|---|---|
| Creational | Prototype | Copy a pre-built grid for a quick game | Puzzle Engine |
| Structural | Facade | One entry point for a new game, a quick game, saving, or a resumed game | Between the controller and the rest of the app |
| Behavioral | Template Method | Fixed steps for making a puzzle, shared by new and quick games | Puzzle Engine |
| Behavioral | Observer | Tell the Front-end when the game changes | Game State → Front-end |
| Behavioral | Memento | Snapshots of the game state, kept in the order they were taken | Game State |
| Behavioral | Command | Run moves, and undo or redo them | Game State |
| Behavioral | Strategy | Choose which hint algorithm to use | Puzzle Engine |
| Behavioral | Iterator | Walk through rows, columns, and 3×3 boxes | Shared Board model |

## Where each pattern lives in the code

All paths are under `src/main/java/sudoku/`.

| Pattern | Role | Class | File |
|---|---|---|---|
| Prototype | Prototype interface | `Prototype<T>` | `model/Prototype.java` |
| | Concrete prototype (deep `copy()`) | `Board`, `Cell` | `model/Board.java`, `model/Cell.java` |
| | Client that clones the stored board | `PrototypePuzzleCreator` | `engine/creation/PrototypePuzzleCreator.java` |
| Facade | Facade | `GameFacade` | `facade/GameFacade.java` |
| | Client | `GameController` | `controller/GameController.java` |
| | Subsystems behind it | `PuzzleCreator`s, `GameStorage`, `GameState` | see their rows |
| Template Method | Abstract class with the `final create(Difficulty)` method | `PuzzleCreator` | `engine/creation/PuzzleCreator.java` |
| | Concrete classes (`obtainCompleteGrid()`) | `ScratchPuzzleCreator`, `PrototypePuzzleCreator` | `engine/creation/` |
| Observer | Observer interface | `GameObserver` | `state/GameObserver.java` |
| | Subject | `GameState` (`addObserver`, `notify…`) | `state/GameState.java` |
| | Concrete observers | `BoardView`, `ControlPanel` | `ui/BoardView.java`, `ui/ControlPanel.java` |
| Memento | Memento | `GameMemento` | `state/GameMemento.java` |
| | Originator (`createMemento`, `restoreMemento`) | `GameState` | `state/GameState.java` |
| | Caretaker | `CommandHistory` (holds `HistoryEntry` records) | `state/CommandHistory.java`, `state/HistoryEntry.java` |
| Command | Command interface | `Command` | `state/Command.java` |
| | Concrete commands | `SetValueCommand`, `ClearCellCommand` | `state/SetValueCommand.java`, `state/ClearCellCommand.java` |
| | Invoker | `CommandHistory.run(command, before)` | `state/CommandHistory.java` |
| | Receiver | `GameState.setValue` | `state/GameState.java` |
| | Client | `GameState.enterDigit`, `GameState.clearCell` | `state/GameState.java` |
| Strategy | Strategy interface | `HintStrategy` | `engine/hint/HintStrategy.java` |
| | Concrete strategies | `RowHintStrategy`, `ColumnHintStrategy`, `BoxHintStrategy` | `engine/hint/` |
| | Context | `HintProvider` | `engine/hint/HintProvider.java` |
| Iterator | Concrete iterators (`Iterator<Cell>`) | `RowIterator`, `ColumnIterator`, `BoxIterator` | `model/RowIterator.java`, `model/ColumnIterator.java`, `model/BoxIterator.java` |
| | Aggregate (`row(i)`, `column(i)`, `box(i)`) | `Board` | `model/Board.java` |
| | Clients | `SudokuChecker`, the three hint strategies | `engine/SudokuChecker.java`, `engine/hint/` |

---

## Creational

### Prototype: Quick game from a pre-built grid

**Purpose:** start a game right away, without waiting for a full grid to be generated (use case 4).

**How it applies:** the completed board stored in Storage is the prototype. For a quick game, `PrototypePuzzleCreator` copies it, and the shared `PuzzleCreator` steps then remove values from the copy. The grid class provides its own `copy()` method, so cloning belongs to the object itself.

`PrototypePuzzleCreator` keeps its own copy of the board it was given, and hands a fresh `copy()` to every quick game. Playing a quick game can never change the stored board. `QuickGameAcceptanceTest` checks this.

**Implementation note:** the clone must be a **deep copy**. In Java, `int[][].clone()` copies only the outer array, so the copy shares its rows with the original. Removing values from that copy would also remove them from the stored board.

---

## Structural

### Facade: Starting and resuming games

**Purpose:** give the `GameController` one simple entry point for the three ways a game can start, and for saving.

**How it applies:** `GameFacade` exposes each way to start a game in two halves. The slow half can run on a background thread, so generating a puzzle never freezes the window:

| Start | Slow half (background thread) | Fast half (Swing's UI thread) |
|---|---|---|
| New game | `createNewPuzzle(difficulty)`, using `ScratchPuzzleCreator` | `startGame(puzzle)` loads it into Game State |
| Quick game | `createQuickPuzzle(difficulty)`, using `PrototypePuzzleCreator` | `startGame(puzzle)` |
| Resume | `loadSave(id)` reads the saved game from Storage | `resumeGame(savedGame)` restores it in Game State |
| Save | — | `saveGame()` reads the puzzle, entries and hints from Game State and writes them through Storage |

The slow half never touches Game State or Swing. Only the fast half loads Game State, so observers are always notified on the UI thread.

Behind the facade are the puzzle creators, Storage, and Game State. The facade handles the game's *lifecycle*: starting, saving, and resuming. Because saving goes through the facade, Game State has no dependency on Storage. In-game actions (moves, undo, redo, hints) go to Game State: board input straight from `InputHandler`, buttons through the `GameController`.

Before starting a new game or a quick game, the `GameController` asks Game State whether there is unfinished progress. If there is, it asks the user (through its `GameView`) to confirm before throwing that progress away (requirement 7).

---

## Behavioral

### Template Method: Making a puzzle

**Purpose:** a new game and a quick game make a puzzle the same way. The only difference is where the full board comes from, so the shared steps are written once.

**How it applies:** an abstract `PuzzleCreator` class defines the steps in a `final` method:

```java
public final Puzzle create(Difficulty difficulty) {
    for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
        Board full = obtainCompleteGrid();               // the step that differs
        checkComplete(full);                             // shared: must be full and valid
        Board start = removeValues(full, difficulty);    // shared: keeps exactly one solution (requirement 1)
        if (start != null) {
            return new Puzzle(full, start, difficulty);  // shared: the playable puzzle
        }
    }
    throw new IllegalStateException(...);
}

protected abstract Board obtainCompleteGrid();
```

`removeValues` returns `null` when one pass can't reach the target number of empty cells, and `create` tries again (up to `MAX_ATTEMPTS = 200`).

`removeValues` works on a copy of the full board. It takes values out one at a time, in a random order, and after each removal it checks that the puzzle still has exactly one solution (`Solver.countSolutions(start, 2) == 1`). If it doesn't, the value is put back.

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

Game State never refers to specific UI classes. It only knows the `GameObserver` interface, so the UI can change without touching the game logic. `GameObserver` gives every method an empty default, so each observer only overrides the events it cares about. `BoardView` repaints on all four events. `ControlPanel` updates the Undo/Redo buttons and the status line, and shows a dialog when the puzzle is solved.

### Command and Memento: Moves, undo, and redo

These two patterns work as a pair. There is **one** history, not two separate ways to undo.

**Command:** every move the user makes is a `Command` object with an `execute()` method. Entering a digit and clearing a cell are both commands.

**Memento:** a `GameMemento` is a snapshot of the game state: the value in every cell, and where each value came from (given, hint, or user). A snapshot is taken just before every move and stored with that move, so the history holds one snapshot per move, in order. `GameMemento` is a public class, but its accessors are package-private, so only Game State can create or read one.

**How they fit together** (the original *Design Patterns* book describes this pairing):

- `CommandHistory` is the caretaker that holds the snapshots. It keeps an undo stack and a redo stack of `HistoryEntry(command, before)` records, where `before` is the snapshot from just before the command ran.
- **Running a move:** Game State takes a snapshot and calls `history.run(command, snapshot)`. The history runs the command, pushes the entry on the undo stack, and clears the redo stack.
- **Undo:** take the last command off the undo stack, restore the snapshot from before it, and put the command on the redo stack.
- **Redo:** take the command off the redo stack, run it again, and put it back on the undo stack.
- The first move is stored with the snapshot of the starting board, so even the first move can be undone.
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

A strategy gives an answer only when exactly one digit is left (the shared `MissingDigit` helper works this out). `HintProvider` is the context. It holds the strategies as a list and tries them in order: row, then column, then box. The player only presses Hint. Each `Hint` records which strategy produced it in its `source` field (`"row"`, `"column"`, `"box"`, or `"solution"`), so a hint always comes from exactly one strategy.

**Checked against the unique solution:** an answer from a strategy is accepted only if it matches the puzzle's solution. Wrong user entries elsewhere could otherwise lead a strategy to a wrong digit. If no strategy finds a matching answer, the hint falls back to the solution's value with source `"solution"`. This is how it is built now. It still needs the user's confirmation; the other option is to give no hint at all.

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
- the hint strategies (`RowHintStrategy` uses `row`, `ColumnHintStrategy` uses `column`, `BoxHintStrategy` uses `box`)

The `Solver` deliberately doesn't use them. Counting solutions runs thousands of times while a puzzle is made, so it works on its own bitmask grid for speed.

The iterators live on the shared Board model rather than in the Puzzle Engine. They only *walk through* cells and don't apply any Sudoku rules, so all puzzle logic still stays in the Engine.

---

## How the patterns connect

```
Front-end ◄── GameObserver notifications (Observer) ── Game State
   │
   ├── InputHandler ── keys and clicks ──► Game State
   │
   └── GameController (workflows, talks back through GameView)
          │
          ├── GameFacade (Facade) ── create / load (background), start / resume / save (UI thread)
          │      ├── PuzzleCreator (Template Method)
          │      │      ├── ScratchPuzzleCreator ───── new game
          │      │      └── PrototypePuzzleCreator ─── quick game (Prototype)
          │      ├── Storage ── GameStorage (files), GameJsonConverter, GameDataValidator
          │      └── Game State
          │
          └── Game State ── hint, undo, redo
                 ├── Command + CommandHistory
                 └── GameMemento (Memento)

Puzzle Engine ── Checker, HintStrategy (Strategy)
Board model ── Row / Column / Box iterators (Iterator), used everywhere
```
