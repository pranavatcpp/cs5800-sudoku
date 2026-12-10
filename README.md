# Sudoku: Monolith Application

Final project, **Part 1: Monolith Application**, for Advanced Software Engineering (CS 5800).

This is a single-computer Java Sudoku game. It was designed by hand, and an LLM produced the implementation under the design and prompts recorded in this repository.

## About the application

Sudoku is a logic puzzle played on a 9×9 grid that is divided into nine 3×3 boxes. The goal is to fill every cell with a digit from 1 to 9 so that each digit appears only once in every row, every column, and every 3×3 box.

The application:
- generates puzzles that have exactly one solution, at three difficulty levels
- offers a quick-start game that uses a pre-built puzzle
- lets the player enter and clear digits with the keyboard, and select cells with the mouse or the arrow keys
- protects the original puzzle cells so they can't be changed
- highlights entries that break the Sudoku rules
- supports undo, redo, and hints
- saves games so they can be resumed later

## Documentation

| Document | Contents |
|---|---|
| [CLAUDE.md](CLAUDE.md) | Project context, requirements, and use cases |
| [architecture.md](architecture.md) | Components, data flow, storage, difficulty levels, and the decision log |
| [design-patterns.md](design-patterns.md) | The design patterns used, where each one sits, and why it fits |
| [build-plan.md](build-plan.md) | The step-by-step build plan, plus the required test cases and the acceptance test list |
| [uml/](uml/) | UML diagrams: four focused diagrams (overview, puzzle creation, gameplay, hints and traversal) and the full class diagram, as PlantUML sources with PNG and SVG renders |
| [prompts.md](prompts.md) | Prompts and AI-assisted instructions used during development |

## Design patterns

The assignment requires at least seven design patterns. This project uses eight:

| Category | Pattern | Use | Main classes |
|---|---|---|---|
| Creational | Prototype | A quick game copies a pre-built grid | `Prototype`, `Board.copy()`, `PrototypePuzzleCreator` |
| Structural | Facade | One entry point to start a new game, start a quick game, or resume a saved game | `GameFacade` |
| Behavioral | Template Method | The fixed sequence of steps for creating a puzzle, shared by new games and quick games | `PuzzleCreator`, `ScratchPuzzleCreator`, `PrototypePuzzleCreator` |
| Behavioral | Observer | The game state notifies the user interface when something changes | `GameObserver`, `GameState`, `BoardView`, `ControlPanel` |
| Behavioral | Memento | Snapshots of the game state, used for undo | `GameMemento`, `GameState`, `CommandHistory` |
| Behavioral | Command | Moves, undo, and redo | `Command`, `SetValueCommand`, `ClearCellCommand` |
| Behavioral | Strategy | Interchangeable hint algorithms | `HintStrategy`, `RowHintStrategy`, `ColumnHintStrategy`, `BoxHintStrategy`, `HintProvider` |
| Behavioral | Iterator | Walking through the rows, columns, and 3×3 boxes of the board | `RowIterator`, `ColumnIterator`, `BoxIterator`, `Board` |

[design-patterns.md](design-patterns.md) explains each pattern in full, with a table of the exact file for every class.

## Tech stack

- **Language:** Java 21
- **Build:** Maven, through the included Maven Wrapper (`./mvnw`)
- **UI:** Swing
- **Storage:** JSON files stored in this repository, read and written with Gson
- **Tests:** JUnit 5

## Setup

### Requirements

- **JDK 21 or newer.** Check with `java -version`.
- Nothing else. You don't need to install Maven: the first time you run `./mvnw`, it downloads the right Maven version and the project's libraries. This step needs an internet connection.

### Build and run

From the project folder:

```bash
./mvnw compile exec:java # build and open the game
./mvnw test             # run all unit and acceptance tests
```

On Windows, use `mvnw.cmd` in place of `./mvnw`.

The game reads and writes its files in `data/` by default. To use a different folder, run `./mvnw compile exec:java -Dsudoku.data=/path/to/folder`. That folder needs a `grids/prototype.json` file.

### How to play

When the window opens, a quick game is already loaded.

| Action | How |
|---|---|
| Select a cell | Click it, or use the arrow keys |
| Enter a digit | Press 1–9 on the main keys or the number pad |
| Clear your entry | Backspace or Delete |
| New game | Pick Easy, Medium, or Hard, then press **New Game** |
| Quick game | Press **Quick Game**, which uses the pre-built board |
| Undo or redo a move | **Undo**, **Redo** |
| Get a hint | Select an empty cell, then press **Hint** |
| Save, or resume a save | **Save**, **Resume…** |

On the board:
- Starting clues are bold black, and they can't be changed.
- Hints are bold green. They're locked, and they can't be undone.
- Your own entries are blue.
- Entries that break a rule are red on pink.
- The selected cell is yellow, and its row, column, and box are light blue.

A wrong digit that breaks no rule is accepted without a warning. The game only reports the puzzle as solved when every cell is correct.

If you have unfinished progress, New Game and Quick Game ask you to confirm before discarding it.

Difficulty is the number of empty cells: Easy has 45, Medium 52, and Hard 59.

### Project layout

```
src/main/java/sudoku/
  SudokuApp.java        entry point
  ui/                   Swing front-end
  facade/               GameFacade
  state/                game state, commands, mementos, observer interface
  engine/               rule checker, solver, board generator
    creation/           puzzle creators (template method)
    hint/               hint strategies
  model/                board, cells, iterators, puzzle, difficulty
  storage/              JSON storage
src/test/java/sudoku/   unit tests, one folder for each package
  acceptance/           acceptance tests, one class per requirement or use case
data/grids/             prototype.json (the pre-built board), generated.json (boards from new games)
data/saves/             saved games, one file per save (not committed to git)
```

### Tests

`./mvnw test` runs 208 tests: unit tests for each package, and 49 acceptance tests in `src/test/java/sudoku/acceptance/`.

- The acceptance tests play the game the way a player would: they click cells and press keys through the input handler, without opening a window.
- Every test uses its own temporary folder, so running the tests never changes `data/`.

## Part 1 deliverables

| Deliverable | Status |
|---|---|
| Project context, requirements, and use cases | Done ([CLAUDE.md](CLAUDE.md)) |
| Architecture | Done ([architecture.md](architecture.md)) |
| Design patterns (at least 7, named and justified) | Done: 8 patterns, with code locations ([design-patterns.md](design-patterns.md)) |
| UML diagrams | Done ([uml/](uml/)) |
| Prompts / AI-assisted instructions | In progress ([prompts.md](prompts.md)) |
| Implementation | Done ([src/main/java/sudoku/](src/main/java/sudoku/)) |
| Unit tests and acceptance tests | Done: 208 tests passing ([src/test/java/sudoku/](src/test/java/sudoku/)) |
| Refactoring summary (before, after, and the benefit) | Not started |
| Setup instructions | Done ([Setup](#setup)) |
| Video summary (Part 1 segment, under 10 minutes) | Not started |
