# Build Plan: Sudoku Monolith (CS 5800 Final, Part 1)

## Context

The design is finished: requirements and use cases are in `CLAUDE.md`, components in `architecture.md`, the 8 patterns in `design-patterns.md`, and the diagrams in `uml/`. No code exists yet.

The app is built **one step at a time**, so each step can be tested before the next one starts. The assignment also requires:
- unit **and** acceptance tests
- at least 7 design patterns, each one findable in the code
- a refactoring pass and setup instructions, later on

### Decisions this plan relies on (confirmed)
- **Java 21** (the installed JDK is 24; set `maven.compiler.release=21`), **Maven**, **Swing**, **JUnit 5**, and **Gson** for JSON.
- **A hint fills in the selected empty cell and locks it.** Once applied:
  - the cell behaves like an original clue and can't be edited
  - the hint can't be undone
  - undo, redo, and save/resume all keep the hinted cell locked

  A hint is **not** a Command and is not part of the undo/redo history.
- **The app tries the hint strategies in order:** row, then column, then box. The player only presses Hint.
- **Difficulty** is the share of empty cells: Easy 55% (45 empty), Medium 64% (52), Hard 73% (59).
- `README.md` is updated **only when the user asks**.

### Hint rule
- **Target:** a hint only works on the **selected cell, and only if it is empty**. No hint is given, and the UI shows a short message, when:
  - no cell is selected
  - the selected cell is a given or a hinted cell
  - the selected cell already holds a user entry
- **Finding the answer (Strategy):** the strategies are tried in order. Each one looks at one unit that contains the selected cell:
  - `RowHintStrategy`: the digits 1–9 not yet in the cell's row
  - `ColumnHintStrategy`: the digits 1–9 not yet in the cell's column
  - `BoxHintStrategy`: the digits 1–9 not yet in the cell's 3×3 box

  A strategy gives an answer only when exactly **one** digit is left in its unit.
- **Checked against the unique solution:** a strategy's answer is accepted only if it matches the puzzle's solution. The user's own entries may be wrong, which could lead a strategy to the wrong digit, and this check stops a wrong hint.
- **Fallback (proposed, confirm at step 3):** if no strategy finds a single digit that matches the solution, the hint uses the solution's value directly. Every hint on an empty cell then succeeds.
- **Locking:** the hinted cell is filled in and marked **locked**, just like a given. Any command that targets it is rejected.

## Directory layout

The packages match the architecture components:

| Package | Contents | Patterns |
|---|---|---|
| `sudoku.model` | Board model | Iterator, Prototype |
| `sudoku.engine` | Sudoku rules and solving | — |
| `sudoku.engine.creation` | Puzzle creators | Template Method, Prototype |
| `sudoku.engine.hint` | Hint strategies | Strategy |
| `sudoku.state` | Game state | Command, Memento, Observer |
| `sudoku.facade` | Entry point for starting and resuming games | Facade |
| `sudoku.storage` | Saving and loading | — |
| `sudoku.ui` | The Swing user interface | — |

Supporting folders:
- **Data:** `data/grids/` and `data/saves/`
- **Tests:** `src/test/java/sudoku/<package>/` for unit tests, and `src/test/java/sudoku/acceptance/` for acceptance tests

Commands and `GameMemento` stay in `sudoku.state`, because they use package-private members of `GameState`.

## Build steps

Every step ends in a **checkpoint**. `./mvnw test` passes, the user reviews and tests that step, and its prompt is logged in `prompts.md`. Only then does the next step start.

### Step 0: Project skeleton ✅
- **Prerequisite:** Maven is not installed. Run `brew install maven` once, either the user or Claude with the user's approval.
- Create `pom.xml`:
  - Java 21
  - JUnit 5 and Gson as dependencies
  - Surefire for running tests
  - an exec or jar plugin, so the app can be run
- Generate the Maven Wrapper (`mvn wrapper:wrapper`). Graders can then build with `./mvnw` without installing Maven.
- Create the empty package folders, `data/grids/`, and `data/saves/`.
- Add a `.gitignore` covering `target/` and `data/saves/*.json`.
- **Checkpoint:** `./mvnw -q test` runs with 0 tests and the build succeeds.

### Step 1: Board model (`sudoku.model`) ✅
- **Classes:**
  - `Cell`: row, column, value, and where the value came from (`GIVEN`, `HINT`, or `USER`). `isLocked()` is true for `GIVEN` and `HINT`. Includes `copy()`.
  - `Board`: a 9×9 grid of `Cell`.
    - `getCell`
    - `row(i)`, `column(i)`, and `box(i)`, each returning an `Iterable<Cell>`
    - `copy()`, a deep copy
    - `emptyCount()`
  - `Prototype<T>`: an interface with `copy()`.
  - `RowIterator`, `ColumnIterator`, `BoxIterator`: each implements `Iterator<Cell>`.
  - `Puzzle`: immutable. Holds the solution, the starting board, and the difficulty.
  - `Difficulty`: an enum with `emptyCells()`.
- **Unit tests:**
  - Each iterator returns the correct 9 cells. Box 4, the centre box, is the key case.
  - `copy()` is truly deep: changing the copy leaves the original unchanged.
  - `Difficulty` maps to 45, 52, and 59 empty cells.
  - `Puzzle` hands out copies, so its boards can't be changed from outside.
  - `isLocked()` is true for `GIVEN` and `HINT` cells, and false for `USER` cells.
- **Checkpoint:** model tests pass.

### Step 2: Engine core (`sudoku.engine`) ✅
- **Classes:**
  - `SudokuChecker`:
    - `findConflicts(board)` returns every cell that has a duplicate in its row, column, or box (requirement 6).
    - `isSolved(board)` is true only when the board is full and has no conflicts (requirement 2).
    - Both use the iterators.
  - `Solver`: `countSolutions(board, limit)` searches by backtracking and stops once it has found `limit` solutions.
  - `BoardGenerator`: `generate()` **only** creates a fully filled, valid 9×9 board. It never removes values and knows nothing about difficulty. It takes a `java.util.Random` seed, so tests are repeatable.
- **Unit tests:**
  - conflicts found in a row, a column, a box, and all three at once
  - a solved grid passes, and a full grid with a duplicate fails, as does a grid with an empty cell
  - `countSolutions` returns 1 for a known single-solution puzzle, and at least 2 for a puzzle with several solutions
  - `BoardGenerator.generate()` returns a board with no empty cells that `SudokuChecker.isSolved` accepts, and different seeds give different boards
- **Checkpoint:** engine tests pass.

### Step 3: Puzzle creation and hints (`sudoku.engine.creation`, `sudoku.engine.hint`) ✅
- **Creation classes:**
  - `PuzzleCreator` (abstract): `final create(d)` runs three steps:
    1. `obtainCompleteGrid()`, which is abstract. Each subclass supplies a full, valid board here.
    2. `removeValues(full, d)`, which takes values out of a copy of the board while keeping **exactly one solution**. It:
       - visits cells in random order
       - removes a cell's value, then checks `Solver.countSolutions(board, 2) == 1`, and puts the value back if the check fails
       - stops once it reaches the difficulty's number of empty cells, and starts again with a new order if it can't get there, up to N attempts
    3. `new Puzzle(full, start, d)`, which returns the playable puzzle.
  - `ScratchPuzzleCreator`: `obtainCompleteGrid()` gets a new board from `BoardGenerator.generate()`.
  - `PrototypePuzzleCreator`: `obtainCompleteGrid()` returns `prototype.copy()`, a deep copy of the stored board.
  - `PuzzleCreator` takes a `java.util.Random` seed for the removal order, so tests are repeatable.
- **Hint classes:**
  - `HintStrategy`: `findValue(board, row, col)` returns the single digit left in its unit, or nothing.
  - `RowHintStrategy`, `ColumnHintStrategy`, `BoxHintStrategy`
  - `Hint`: a record with the row, column, value, and source (which strategy found it, or "solution" for the fallback)
  - `HintProvider`: `getHint(board, solution, row, col)`. It:
    1. rejects any cell that isn't empty
    2. tries the strategies in order
    3. accepts the first answer that matches the solution
    4. otherwise falls back to the solution's value
- **Unit tests:**
  - **Only one valid solution after values are removed:** for each difficulty, and for both creators, `Solver.countSolutions(puzzle.start, 2) == 1` holds on the finished puzzle. The test checks the returned puzzle itself, not just the creator's internal checks.
  - For each difficulty, a created puzzle has the exact number of empty cells.
  - Every value left in the puzzle matches the full board it came from.
  - `ScratchPuzzleCreator` uses `BoardGenerator`, checked with a fake generator that returns a fixed board.
  - The prototype's stored grid is unchanged after a quick-game creation.
  - Each strategy finds the answer when its unit has exactly one digit left, and returns nothing when more than one is left.
  - The strategies are tried in order: row, then column, then box.
  - **A hint never comes from more than one strategy at once:** on a cell where the row, column, and box strategies could all answer, `getHint` returns exactly one `Hint`, with a single source (row). Spy strategies record their calls, and the test checks that column and box were never called once row succeeded.
  - A strategy answer that disagrees with the solution, because of a wrong user entry, is rejected.
  - The fallback uses the solution's value when no strategy finds a single digit.
  - Asking for a hint on a given, a hinted cell, or a filled cell returns no hint.
- **Checkpoint:** generation is timed. A Hard puzzle is created in under about 2 seconds on average.

### Step 4: Game state (`sudoku.state`) ✅
- **Classes:**
  - `GameState`: holds the puzzle, the board, the selection, the conflicts, the solved flag, the hinted cells, and the observers.
  - `GameObserver`
  - `Command`, with `SetValueCommand` and `ClearCellCommand`. There is no hint command.
  - `CommandHistory`, `HistoryEntry`, and `GameMemento`
  - `GameState.applyHint()` asks the `HintProvider` for a hint on the selected cell. It writes the value directly into the board, not through a Command, marks the cell as `HINT` (which locks it), and adds the cell to the list of hinted cells.
- **Rules:**
  - Edits to locked cells (givens and hinted cells) are rejected (requirement 4).
  - A new command clears the redo stack.
  - **Applying a hint also clears the redo stack.** Otherwise, redo could replay an older move onto the cell that is now locked.
  - **Undo keeps hinted cells.** `GameState` keeps its own list of hinted cells, separate from the undo history. `restoreMemento` restores the snapshot, then puts every hinted cell back, locked. Undoing past the point where a hint was used never removes it.
  - After every change, Game State recomputes the conflicts and the solved flag, then notifies observers.
  - `hasUnfinishedProgress()` is true when the user has entered something or used a hint, and the puzzle isn't solved.
  - **Wrong values are accepted without alerting the user.** Game State never compares an entry with the solution. Any digit 1–9 in an unlocked cell is stored. The only feedback is conflict highlighting when the digit breaks a row, column, or box rule (requirement 6). A digit that breaks no rule but differs from the solution shows nothing.
  - **The user can change their own entries.** A `USER` cell can be overwritten with another digit or cleared, and each change is a normal undoable command.
- **Unit tests:**
  - Neither a given cell nor a hinted cell can be changed.
  - Undo and redo work, including undoing the first move.
  - A new move clears redo, and so does applying a hint.
  - A hint only ever applies to the selected empty cell.
  - Each event reaches the observers, checked with a test fake that implements `GameObserver`.
  - A memento restores both the values and the cell origins.
  - **A hint can't be undone:** start a game, apply a hint with no other moves, and call `undo()`. The hinted cell is still filled and locked, and the undo stack is empty, because a hint never goes on it.
  - **Undo doesn't remove hints:** make moves, apply a hint, make more moves, then undo every move. The hinted cell stays filled and locked the whole time.
  - **Undo goes back exactly one snapshot:** after moves 1 to N, `undo()` makes the whole board equal to the snapshot taken before move N, checking every cell's value and origin and not just the cell that changed. Undoing again matches the snapshot before move N−1.
  - **A snapshot is kept after every user move:** each `SetValueCommand` and `ClearCellCommand` adds exactly one history entry. Snapshots already stored don't change when later moves are made, because a memento keeps its own copy and isn't affected by changes to the board.
  - **Wrong values are kept without an alert:** enter a digit that doesn't match the solution, once with no rule conflict and once with a conflict. In both cases the digit is stored. The observer receives only `boardChanged` (no error or alert event). The conflict case also lists the cell in the conflicts.
  - **The user can change their own entries:** enter 5, overwrite it with 7, then clear it. Each step is applied and is a separate undoable move. A given or hinted cell refuses the same changes.
- **Checkpoint:** state tests pass.

### Step 5: Storage (`sudoku.storage`) ✅
- `GameStorage` uses Gson. It takes the data directory as a constructor argument, so tests can use a temporary directory. Its methods:
  - `loadPrototypeGrid()`
  - `saveCompletedGrid(board)`, which appends to `generated.json`
  - `saveGame(savedGame)`, which writes a file named `yyyy-MM-dd_HH-mm-ss.json`
  - `listSaves()` and `loadGame(id)`
- `SavedGame` holds:
  - the save time
  - the puzzle (solution, starting board, and difficulty)
  - the user's entries
  - the **hinted cells**, stored separately so the original puzzle can still be told apart from hints
- Add a real `data/grids/prototype.json`, containing a known valid complete grid.
- **Unit tests:**
  - Saving and then loading gives back the same givens and entries (requirement 8).
  - Hinted cells come back filled in and locked after resuming.
  - Saves are listed in date order.
  - The prototype loads, and `SudokuChecker` accepts it as solved.
- **Checkpoint:** storage tests pass.

### Step 6: Facade (`sudoku.facade`) ✅
- `GameFacade` wires the creators, storage, and Game State together. Each way of starting a game is split into two halves, so the slow work can run off Swing's UI thread (see step 7):
  - **Slow half: safe on a background thread.** These never touch Game State or Swing.
    - `createNewPuzzle(d): Puzzle`, using the scratch creator
    - `createQuickPuzzle(d): Puzzle`, using the prototype creator
    - `loadSave(id): SavedGame`, which reads the JSON file
  - **Fast half: run on Swing's UI thread (the event dispatch thread).** These load Game State, which notifies the observers.
    - `startGame(puzzle)`, for a new game or a quick game
    - `resumeGame(savedGame)`
  - `listSaves()`
- **Unit tests:**
  - Each start path loads Game State correctly and sends `gameLoaded`.
  - The `create…` and `loadSave` methods don't change Game State and don't notify observers.
- **Checkpoint:** facade tests pass.

### Step 7: Swing UI (`sudoku.ui`, `SudokuApp`) ✅
- **`BoardView`** (a `JPanel`, implements `GameObserver`):
  - draws the grid with thick lines around each box
  - shows givens and hinted cells in bold, so both read as locked clues
  - shows the selected cell and conflicting cells in highlight colours
- **`InputHandler`** (a `KeyListener` and `MouseListener`):
  - digits 1–9 enter a value
  - Backspace and Delete clear a cell
  - arrow keys move the selection
  - any other key is ignored (requirement 3)
- **`ControlPanel`** has these controls:
  - New Game, with a difficulty picker
  - Quick Game
  - Save
  - Resume, which picks from a list of saves
  - Undo and Redo
  - Hint, which applies to the selected cell and shows a short message if that cell isn't empty

  New Game and Quick Game ask for confirmation through `JOptionPane` when there is unfinished progress (requirement 7).
- **Threading: puzzle generation never runs on Swing's UI thread.** Generating a Hard puzzle can take a moment, and running it on that thread would freeze the window.
  - **One rule:** Game State and every Swing component are only touched on the UI thread (the event dispatch thread). The background thread only runs the facade's slow half (`createNewPuzzle`, `createQuickPuzzle`, `loadSave`), which touches neither.
  - **New Game, Quick Game, and Resume** each run in a `SwingWorker`:
    1. On the UI thread: ask for confirmation if needed, disable New/Quick/Resume/Hint/Undo/Redo and board input, and show "Generating…".
    2. `doInBackground()` calls the facade's slow half.
    3. `done()` runs back on the UI thread. It gets the result and calls `startGame` or `resumeGame`. Observers are then notified on the UI thread, so `BoardView` redraws safely.
    4. Controls are re-enabled. If generation failed, an error message is shown and the current game is kept.
  - Disabling the controls while the worker runs means two puzzles can never be generated at once, and the board can't be edited mid-load.
- **`SudokuApp.main`** builds everything and opens the window inside `SwingUtilities.invokeLater`, so the UI is created on the UI thread.
- **Unit test:** with a fake facade, check that `create…` runs off the UI thread (`SwingUtilities.isEventDispatchThread()` is false) and `startGame` runs on it.
- **Checkpoint:** a manual run with `./mvnw exec:java`, where the user plays a game. While a Hard puzzle generates, the window stays responsive and shows "Generating…".

### Step 8: Acceptance tests (`sudoku.acceptance`) ✅
There is one JUnit test class for each requirement and use case. The tests drive `GameFacade` and `GameState` directly, with no Swing involved, and each class name shows what it covers:

| Test class | Covers |
|---|---|
| `GeneratePuzzleAcceptanceTest` | requirement 1, use cases 1 and 3 |
| `SolvedDetectionAcceptanceTest` | requirement 2 |
| `KeyboardInputAcceptanceTest` | requirement 3, through `InputHandler` key mapping with no window |
| `GivenCellsProtectedAcceptanceTest` | requirement 4 |
| `SelectionAcceptanceTest` | requirement 5 |
| `ConflictHighlightAcceptanceTest` | requirement 6 |
| `NewGameConfirmationAcceptanceTest` | requirement 7, via `hasUnfinishedProgress` |
| `SaveResumeAcceptanceTest` | requirement 8, use case 6 |
| `HintAcceptanceTest` | use case 2: a hint fills the selected empty cell with the solution's value and locks it, and comes from only one strategy. It can't be undone, and the cell stays locked through undo, redo, and save/resume |
| `IncorrectEntryAcceptanceTest` | a wrong digit is stored without any alert; only rule conflicts are highlighted (requirement 6) |
| `EditOwnEntriesAcceptanceTest` | the user can overwrite and clear digits they entered, but not givens or hints (requirement 4) |
| `QuickGameAcceptanceTest` | use case 4 |
| `UndoRedoAcceptanceTest` | use case 5: each undo goes back exactly one snapshot, and a snapshot is kept after every user move |

- So that key mapping can be tested without a window, `InputHandler` keeps its logic in a plain method, `handleKeyCode(int)`.
- **Checkpoint:** the full `./mvnw test` passes.

### Step 9: Docs sync (after the code works) ✅
- Update `architecture.md` and `design-patterns.md`:
  - Maven, Swing, and Gson
  - the actual class locations for each pattern, which the assignment asks for
- Update `uml/3-gameplay.puml` and `uml/4-hints-and-traversal.puml` to show:
  - `GameState.applyHint()`
  - locked `HINT` cells
  - `HintStrategy.findValue(board, row, col)`
- `README.md` changes, such as setup instructions and deliverable status, happen **only when the user asks.**

The later assignment items, the refactoring pass with its before/after summary and the video, are not part of this plan.

## Required test cases

These test cases were asked for by name. Each one has a unit test in the step shown, and an acceptance test in step 8.

| # | Test case | Unit test in | Acceptance test |
|---|---|---|---|
| 1 | Only one valid solution remains after values are removed | Step 3 | `GeneratePuzzleAcceptanceTest` |
| 2 | A hint never comes from more than one strategy at once | Step 3 | `HintAcceptanceTest` |
| 3 | Hints can't be undone | Step 4 | `HintAcceptanceTest` |
| 4 | Undo goes back exactly to the previous snapshot | Step 4 | `UndoRedoAcceptanceTest` |
| 5 | A snapshot is kept after each user move | Step 4 | `UndoRedoAcceptanceTest` |
| 6 | Undo doesn't remove hints | Step 4 | `HintAcceptanceTest` |
| 7 | Incorrect values are still stored, without alerting the user | Step 4 | `IncorrectEntryAcceptanceTest` |
| 8 | The user can change the values they entered themselves | Step 4 | `EditOwnEntriesAcceptanceTest` |

## Verification
- **After each step:** `./mvnw test` passes, and the step's checkpoint lists the new tests.
- **End to end:**
  1. `./mvnw exec:java` opens the window.
  2. Start an Easy new game. Enter some digits, including one that causes a conflict, and check that it is highlighted.
  3. Try undo and redo.
  4. Select an empty cell and use a hint. The cell fills in, can't be edited, and stays filled after undo.
  5. Save, then start a new game. The confirmation prompt should appear.
  6. Resume the save. Check that the board is restored, with the hinted cell still locked.
  7. Start a quick game.
  8. Finish a puzzle and check that "solved" is shown.
- **Pattern check:** each of the 8 patterns maps to a named class in the table that step 9 adds to `design-patterns.md`.
