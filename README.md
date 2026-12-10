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
| [refactoring.md](refactoring.md) | The refactoring pass: three refactorings, each with before, after, and the benefit |
| [build-plan.md](build-plan.md) | The step-by-step build plan, plus the required test cases and the acceptance test list |
| [uml/](uml/) | UML diagrams: four focused diagrams (overview, puzzle creation, gameplay, hints and traversal) and the full class diagram, as PlantUML sources with PNG and SVG renders |
| [prompts.md](prompts.md) | Prompts and AI-assisted instructions used during development |

## Design patterns

The assignment requires at least seven design patterns. This project uses eight:

| Category | Pattern | Use | Main classes |
|---|---|---|---|
| Creational | Prototype | A quick game copies a pre-built grid | `Prototype`, `Board.copy()`, `PrototypePuzzleCreator` |
| Structural | Facade | One entry point to start a new game, start a quick game, save, or resume a saved game | `GameFacade` |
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

These steps take a fresh computer to a running game. They work on macOS, Linux, and Windows.

### 1. Install Java 21 or newer

You need a **JDK** (Java Development Kit) version 21 or newer. Nothing else is required: Maven doesn't need to be installed, because the project includes the Maven Wrapper.

Check what you have:

```bash
java -version
```

If that prints version 21 or higher, go to step 2. Otherwise, install a JDK:

| System | Command |
|---|---|
| macOS (Homebrew) | `brew install openjdk@21` |
| Windows | `winget install EclipseAdoptium.Temurin.21.JDK` |
| Ubuntu / Debian | `sudo apt install openjdk-21-jdk` |
| Any system | Download a JDK from [adoptium.net](https://adoptium.net/) |

Open a new terminal afterwards and run `java -version` again. The Maven Wrapper finds Java through `JAVA_HOME`, or through `java` on your `PATH`.

### 2. Get the code

```bash
git clone https://github.com/pranavatcpp/cs5800-sudoku.git
cd cs5800-sudoku
```

Run every command below from this folder. The game reads its puzzle files from `data/`, relative to the folder you run it from.

### 3. Run the game

**macOS / Linux:**

```bash
./mvnw compile exec:java
```

**Windows (Command Prompt or PowerShell):**

```bat
.\mvnw.cmd compile exec:java
```

- The first run downloads Maven and the project's libraries into `~/.m2`, so it needs an internet connection and takes a minute or two. Later runs start in a few seconds.
- The Sudoku window opens with a quick Easy game already loaded. See [How to play](#how-to-play).
- Close the window to stop the game.

### 4. Run the tests

```bash
./mvnw test          # Windows: .\mvnw.cmd test
```

The run should end with `Tests run: 234, Failures: 0, Errors: 0` and `BUILD SUCCESS`. See [Tests](#tests) for what they cover.

### Optional: open in an IDE

- **IntelliJ IDEA:** File → Open, then choose the project folder. IntelliJ detects `pom.xml`. Run `sudoku.SudokuApp`. The working directory must be the project folder, which is the default.
- **VS Code:** install the *Extension Pack for Java*, open the folder, and run `SudokuApp.java`.

### Optional: use a different data folder

By default, saves go to `data/saves/`. To keep them somewhere else:

```bash
./mvnw compile exec:java -Dsudoku.data=/path/to/folder
```

That folder needs a `grids/prototype.json`. You can copy it from `data/grids/`.

### Troubleshooting

| Problem | Fix |
|---|---|
| `permission denied: ./mvnw` | Run `chmod +x mvnw`, then try again |
| `release version 21 not supported`, or `JAVA_HOME is not defined correctly` | Your JDK is older than 21, or `JAVA_HOME` points to an old one. Install JDK 21+ (step 1) and set `JAVA_HOME` to it |
| A dialog says it "could not load the quick-game board" | You ran the game from another folder. `cd` into the project folder and run it again |
| No window appears on a remote server or in a container | Swing needs a desktop display. Run the game on a computer with a screen. The tests (`./mvnw test`) don't need one |
| The first run fails while downloading | Check your internet connection or proxy, then run the command again |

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
  ui/                   Swing front-end (board, buttons and dialogs, keyboard input)
  controller/           GameController: the game workflows (new, quick, resume, save, hint)
  facade/               GameFacade
  state/                game state, commands, mementos, observer interface
  engine/               rule checker, solver, board generator
    creation/           puzzle creators (template method)
    hint/               hint strategies
  model/                board, cells, iterators, puzzle, difficulty
  storage/              file handling, JSON conversion, data validation
src/test/java/sudoku/   unit tests, one folder for each package
  acceptance/           acceptance tests, one class per requirement or use case
data/grids/             prototype.json (the pre-built board), generated.json (boards from new games)
data/saves/             saved games, one file per save (not committed to git)
```

### Tests

`./mvnw test` runs 234 tests: unit tests for each package, and 51 acceptance tests in `src/test/java/sudoku/acceptance/`.

- The acceptance tests play the game the way a player would: they click cells and press keys through the input handler, without opening a window.
- The game workflows (confirm before discarding progress, save, resume, errors) are tested through the controller with a scripted view, also without a window.
- Every test uses its own temporary folder, so running the tests never changes `data/`.

## Part 1 deliverables

| Deliverable | Status |
|---|---|
| Project context, requirements, and use cases | Done ([CLAUDE.md](CLAUDE.md)) |
| Architecture | Done ([architecture.md](architecture.md)) |
| Design patterns (at least 7, named and justified) | Done: 8 patterns, with code locations ([design-patterns.md](design-patterns.md)) |
| UML diagrams | Done ([uml/](uml/)); PNG/SVG renders refreshed after the refactoring |
| Prompts / AI-assisted instructions | In progress ([prompts.md](prompts.md)) |
| Implementation | Done ([src/main/java/sudoku/](src/main/java/sudoku/)) |
| Unit tests and acceptance tests | Done: 234 tests passing ([src/test/java/sudoku/](src/test/java/sudoku/)) |
| Refactoring summary (before, after, and the benefit) | Done ([refactoring.md](refactoring.md)) |
| Setup instructions | Done ([Setup](#setup)) |
| Video summary (Part 1 segment, under 10 minutes) | Not started |
