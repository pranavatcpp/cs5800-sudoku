# Refactoring Summary

This is the refactoring pass for Part 1. Each of the three refactorings below is described as the code was **before**, how it is **after**, and what it **gains**. The behaviour seen by the player did not change: every existing unit and acceptance test still passes. The full suite grew from 208 to 234 tests, because the new classes now have tests of their own.

---

## 1. Saving moved out of Game State

### Before
- `GameState` held a `GameStorage` field and had `save()` and `save(LocalDateTime)` methods. These built a `SavedGame` and wrote it to disk.
- Game State was the model of the current game, and it also knew how games are stored. The `sudoku.state` package depended on `sudoku.storage`.
- Saving and loading were split across two places: **loading** went through `GameFacade` (`loadSave`, `resumeGame`), but **saving** went through `GameState`.
- `GameState` had three constructors, including versions with and without storage, and saving could fail with "this game state has no storage".

### After
- `GameState` has no storage field and no `save` methods. It only exposes what a save needs: `getPuzzle()`, `getUserEntries()`, and `getHints()`. It can still be rebuilt from a save with `restore(...)`.
- `GameFacade.saveGame()` reads that data from Game State, builds the `SavedGame`, and writes it through `GameStorage`. It sits next to `loadSave` and `resumeGame`.

| | Before | After |
|---|---|---|
| Who saves | `GameState.save()` | `GameFacade.saveGame()` |
| `sudoku.state` imports `sudoku.storage` | Yes | No |
| `GameState` constructors | 3, one taking storage | 2, neither taking storage |

### Benefit
- **Single responsibility:** Game State only models the game: moves, undo, hints, and conflicts.
- **One place for the game's lifecycle:** the facade now starts, saves, and resumes a game, so all of save/resume lives in one class.
- **Fewer dependencies:** the state layer no longer depends on files or JSON, so it can be built and tested with no storage at all.

---

## 2. Game workflows moved out of `ControlPanel` into `GameController`

### Before
`ControlPanel`, a Swing `JPanel`, did three jobs:
1. It laid out the buttons and the status line.
2. It showed dialogs.
3. It ran every **workflow** itself:
   - asking before discarding progress (requirement 7)
   - marking the screen busy
   - starting a `SwingWorker` for the slow half and running the fast half afterwards
   - reporting errors
   - listing saves and letting the player choose one
   - saving
   - turning a hint into a status message

None of this logic could be tested without opening Swing dialogs, so the workflows had no tests.

### After
- **New package `sudoku.controller`:**
  - `GameController` owns the workflows: `newGame`, `quickGame`, `resume`, `save`, `hint`, `undo`, and `redo`. It also ignores requests while a game is loading.
  - `GameView` is an interface for what the controller needs from the screen: `confirmDiscard`, `chooseSave`, `showStatus`, `showMessage`, `showError`, and `setBusy`.
  - `TaskRunner` is an interface for running slow work. In the app it is `BackgroundTask::run`, which uses a `SwingWorker`.
- **`ControlPanel` is now only the view.** Each button calls the controller, and the panel implements `GameView` with `JOptionPane` dialogs and the status label. It is still an observer, keeping the buttons in step with the game.

| | Before | After |
|---|---|---|
| Where the requirement 7 check lives | `ControlPanel` (Swing) | `GameController` (no Swing) |
| Background work | `ControlPanel` calls `BackgroundTask` directly | Through the `TaskRunner` interface |
| Workflow tests | None (needed real dialogs) | `GameControllerTest` (12 tests) and 2 controller-driven acceptance tests in `NewGameConfirmationAcceptanceTest` |

### Benefit
- **Separation of concerns:** the panel decides how things look, and the controller decides what happens and in what order.
- **Testable workflows:** tests give the controller a scripted `GameView` and a `TaskRunner` that runs at once. Discard confirmation, cancelling, damaged saves, error recovery (controls re-enabled, current game kept), and ignoring clicks while busy are now all tested without a window.
- **Easier to change the UI:** a different front-end only has to implement `GameView`.

---

## 3. `GameStorage` split into file handling, JSON conversion, and validation

### Before
One class, `GameStorage`, did all of this:
- folder layout, file names, save ids, and listing saves
- reading and writing files
- the Gson setup and every private JSON data class
- converting between the JSON shapes and `Board`, `Puzzle`, `SavedGame`, and `Hint`
- checking that grids are solved

Saved games were only checked for **form**: valid JSON and 9×9 grids. Their **content** wasn't checked. A hand-edited save, for example with an entry on top of a given or a hint that doesn't match the solution, loaded without complaint. It then failed later with an `IllegalArgumentException` inside `GameState.restore`.

### After
`GameStorage` is split into three classes:

| Class | Responsibility | Knows about |
|---|---|---|
| `GameStorage` | **Files only:** paths, ids, collision suffixes, listing, reading and writing text | Files, not JSON |
| `GameJsonConverter` | **JSON ⇄ objects:** the Gson setup and the JSON data classes. Checks only the form of the data | JSON, not files or Sudoku rules |
| `GameDataValidator` | **Content:** grids are full and valid; a save's entries are 0–9 and not on givens; hints aren't on givens or entries, appear once, and match the solution | Sudoku rules, not JSON or files |

`GameStorage` validates saved games before writing and after reading, and checks that prototype and newly stored completed grids are solved. Reading the generated-grid collection currently checks its structure, not Sudoku validity.

### Benefit
- **Single responsibility:** each class has one reason to change. Changing the JSON format touches only the converter. Adding a rule touches only the validator. Moving the files touches only `GameStorage`.
- **Damaged saves are caught at the boundary:** a broken save is reported as a `StorageException` when it is loaded. The controller shows it in an error dialog, and the current game is kept. An invalid game can't be written in the first place.
- **Testable without files:** `GameJsonConverterTest` and `GameDataValidatorTest` work on strings and objects. A storage test also hand-edits a save file to check that tampering is caught.
- **The refactoring found a bad test:** an old storage test saved a hint on a cell that was a given. The new validator rejected it, and the test was corrected.

---

## Verification
- `./mvnw test`: 234 tests, 0 failures.
- `./mvnw exec:java`: the app opens straight into a quick game, as before.
- The docs were updated to match: [architecture.md](architecture.md) (overview, components, flows, decisions), [design-patterns.md](design-patterns.md) (Facade), and the UML sources in [uml/](uml/). The PNG and SVG images have been re-rendered.
