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

**How it applies:** the completed grid stored in Storage is the prototype. A quick game starts from a clone of it, then erases cells from the copy. The grid class provides its own `copy()` method, so cloning belongs to the object itself.

**Implementation note:** the clone must be a **deep copy**. In Java, `int[][].clone()` copies only the outer array, so the copy shares its rows with the original. Erasing cells from that copy would also erase them from the stored grid.

---

## Structural

### Facade: Starting and resuming games

**Purpose:** give the Front-end one simple entry point for the three ways a game can start.

**How it applies:** `GameFacade` exposes:

- `newGame(difficulty)`: makes a puzzle from scratch (`ScratchPuzzleCreator`) and loads it into Game State.
- `quickGame(difficulty)`: makes a puzzle from the stored prototype (`PrototypePuzzleCreator`) and loads it into Game State.
- `resumeGame(save)`: reads a saved game from Storage and restores it in Game State.

Behind the facade are the puzzle creators, Storage, and Game State. The facade only handles *starting* a game. In-game actions (moves, undo, redo, save) go straight from the Front-end to Game State.

Before calling `newGame` or `quickGame`, the Front-end asks Game State whether there is unfinished progress. If there is, it asks the user to confirm before throwing that progress away (requirement 7).

---

## Behavioral

### Template Method: Making a puzzle

**Purpose:** a new game and a quick game make a puzzle the same way, except for where the complete grid comes from. The shared steps are written once.

**How it applies:** an abstract `PuzzleCreator` class defines the steps in a `final` method:

```java
public final Puzzle create(Difficulty difficulty) {
    Grid full = obtainCompleteGrid();            // the step that differs
    Grid start = eraseCells(full, difficulty);   // shared
    ensureSingleSolution(start);                 // shared (requirement 1)
    return new Puzzle(full, start, difficulty);  // shared
}

protected abstract Grid obtainCompleteGrid();
```

Two subclasses each fill in the one step that differs:

| Subclass | `obtainCompleteGrid()` | Used for |
|---|---|---|
| `ScratchPuzzleCreator` | Generates a new complete grid | New game |
| `PrototypePuzzleCreator` | Clones the stored grid (Prototype) | Quick game |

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

### Strategy: Hints

**Purpose:** choose which hint algorithm runs when the user asks for a hint.

**How it applies:** a `HintStrategy` interface has one implementation per algorithm. For example:

- `RowHintStrategy`: looks through the rows to find a hint
- `ColumnHintStrategy`: looks through the columns to find a hint
- `BoxHintStrategy`: looks through the 3×3 boxes to find a hint

Hint strategies are puzzle logic, so they live in the Puzzle Engine. Each one uses the matching board iterator. New strategies can be added without changing the code that calls them.

**Still open:**
- what a hint actually does (for example, show a value or point at a cell)
- who chooses the strategy: the user or the app
- whether using a hint is a Command that can be undone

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
   ├── GameFacade (Facade) ── newGame / quickGame / resumeGame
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
