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
| [prompts.md](prompts.md) | Prompts and AI-assisted instructions used during development |

## Design patterns

The assignment requires at least seven design patterns. This project uses eight:

| Category | Pattern | Use |
|---|---|---|
| Creational | Prototype | A quick game copies a pre-built grid |
| Structural | Facade | One entry point to start a new game, start a quick game, or resume a saved game |
| Behavioral | Template Method | The fixed sequence of steps for creating a puzzle, shared by new games and quick games |
| Behavioral | Observer | The game state notifies the user interface when something changes |
| Behavioral | Memento | Snapshots of the game state, used for undo |
| Behavioral | Command | Moves, undo, and redo |
| Behavioral | Strategy | Interchangeable hint algorithms |
| Behavioral | Iterator | Walking through the rows, columns, and 3×3 boxes of the board |

[design-patterns.md](design-patterns.md) explains each pattern in full.

## Tech stack

- **Language:** Java
- **Storage:** JSON files stored in this repository

## Setup

To be added once the implementation exists.

## Part 1 deliverables

| Deliverable | Status |
|---|---|
| Project context, requirements, and use cases | Done ([CLAUDE.md](CLAUDE.md)) |
| Architecture | Done ([architecture.md](architecture.md)) |
| Design patterns (at least 7, named and justified) | Designed ([design-patterns.md](design-patterns.md)). Code locations will be added after implementation. |
| UML diagrams | Not started |
| Prompts / AI-assisted instructions | In progress ([prompts.md](prompts.md)) |
| Implementation | Not started |
| Unit tests and acceptance tests | Not started |
| Refactoring summary (before, after, and the benefit) | Not started |
| Setup instructions | Not started |
| Video summary (Part 1 segment, under 10 minutes) | Not started |
