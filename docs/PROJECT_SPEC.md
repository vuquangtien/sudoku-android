# Sudoku Puzzle Game — Product Specification (M00)

**Status:** Proposed for Project Director review. This is an internal starting specification, not an instructor-issued rubric. No official assignment brief, rubric, or deadline has been supplied.

## 1. Product overview

A single-player, offline-first Android Sudoku game for standard 9×9 Sudoku. A player starts a puzzle at a selected difficulty, enters values, receives clear conflict feedback, and can pause and resume. Local generation and validation make play independent of network availability. Room and Preferences DataStore are proposed for durable game/history data and settings.

## 2. Goals and non-goals

### Goals

- Deliver a clear, explainable native Android application using Kotlin and Material 3.
- Make Sudoku rules and puzzle correctness independently testable on Kotlin/JVM.
- Provide a complete core play loop, protect original clues, and preserve an interrupted game.
- Make common actions understandable through visible state, accessible labels, and consistent navigation.
- Keep requirements, implementation, and tests traceable by IDs.

### Non-goals for the proposed first release

- Multiplayer, accounts, cloud synchronization, leaderboards, backend, ads, payments, or third-party analytics.
- Variants such as diagonal, killer, or irregular Sudoku.
- Claiming a particular feature or technology is required by the course before official instructions arrive.
- Artificially adding internet access. Locally generated puzzles and local records have no current online dependency or user benefit that justifies networking.

## 3. User stories

- **US-01:** As a player, I want to start a puzzle at a chosen difficulty so I can play at a suitable challenge.
- **US-02:** As a player, I want to select a cell and enter or erase a digit so I can solve the grid.
- **US-03:** As a player, I want clues to be protected and conflicts to be explained so I can understand mistakes without changing the puzzle.
- **US-04:** As a player, I want notes, undo, and hints so I can work through a puzzle deliberately.
- **US-05:** As a player, I want a timer I can pause and a game I can resume after leaving the app.
- **US-06:** As a player, I want completion feedback and a result summary.
- **US-07:** As a returning player, I want to review local history and basic statistics.
- **US-08:** As a player, I want appearance and assistance preferences, including light/dark theme.
- **US-09:** As a player using accessibility services or a larger screen, I want readable, labelled controls and adaptable layout.

## 4. Functional requirements

Priority labels are proposed planning priorities: **P0** core playable release, **P1** supporting features, **P2** optional extension. They are not course requirements.

| ID | Priority | Requirement | Acceptance summary |
|---|---|---|---|
| FR-01 | P0 | Start a 9×9 puzzle at one of the offered difficulty levels. | New game creates 81 cells, a complete solution, and a puzzle with exactly one solution; difficulty is recorded. |
| FR-02 | P0 | Select a cell and enter digits 1–9 using an on-screen number pad. | Selected cell is visible; input updates only an editable cell and UI state follows the resulting session state. |
| FR-03 | P0 | Preserve immutable givens. | A given cannot be overwritten or erased through any game command; engine/session tests cover it. |
| FR-04 | P0 | Validate player entries and show conflicts. | Duplicate values in a row, column, or 3×3 box are identifiable; feedback is not communicated by color alone. A mistake setting may optionally also compare entries with the stored solution. |
| FR-05 | P0 | Highlight selected cell, its row/column/box, and equal digits. | Highlight updates with selection and remains distinguishable in light and dark themes. |
| FR-06 | P0 | Detect puzzle completion. | Completion requires every cell filled with the puzzle solution and no remaining conflicts; show a result state once. |
| FR-07 | P0 | Track play time with pause/resume. | Timer advances only during active foreground play; explicit pause and app background/process restoration stop it until resumed. |
| FR-08 | P0 | Save and restore an in-progress game. | Restore puzzle, solution, givens, player values, notes, difficulty, elapsed time, and status from local storage without changing givens. |
| FR-09 | P1 | Toggle pencil notes for an editable cell. | Notes are digits 1–9, distinct from its value, and are preserved/restored. Auto-removal of peer notes is not assumed. |
| FR-10 | P1 | Undo the most recent player action. | Undo reverses a value, erase, or note edit in reverse order; it cannot change givens. Completion and hint commands have documented undo behavior. |
| FR-11 | P1 | Erase an editable cell. | Erase clears its value and, according to the chosen interaction rule, its notes; it never changes a given. |
| FR-12 | P1 | Offer a hint for the selected or next eligible cell. | Hint applies a solution-consistent value and records it as a player action; a clear message is shown if no eligible cell exists. |
| FR-13 | P1 | Display local play history. | Completed games can be listed with date, difficulty, elapsed time, and outcome; empty/error states are present. |
| FR-14 | P1 | Display basic statistics derived from local history. | Counts and simple time summaries are reproducible from stored results; no cloud data is required. |
| FR-15 | P1 | Provide settings including theme and assistance preferences. | Preferences survive relaunch and are applied consistently. |
| FR-16 | P1 | Adapt layout and expose accessibility information. | Board and controls remain usable across compact and expanded widths; cell semantics include row, column, value, given/editable state, selection, and conflict. |
| FR-17 | P2 | Provide optional enhancements only after review. | Any additional mode or online feature requires a clear user benefit and Project Director/course-scope review before implementation. |

## 5. Non-functional requirements

These are proposed internal quality goals, not instructor-published thresholds.

- **NFR-01 Correctness:** Engine operations must preserve Sudoku row, column, and box constraints; generation accepts only a unique-solution puzzle.
- **NFR-02 Testability:** Engine has no Android dependencies and runs as Kotlin/JVM unit tests.
- **NFR-03 Responsiveness:** Grid edits and selection feel immediate; generation/solver work must not block the main thread. Establish measured performance budgets during M02 on available target devices.
- **NFR-04 Resilience:** Persist a recoverable snapshot at meaningful transitions and when the app backgrounds; incomplete writes must not corrupt the last valid session.
- **NFR-05 Privacy/offline:** No personal data or network access is needed for core play. Keep game data on-device and provide a clear local-data policy if distribution requires one.
- **NFR-06 Accessibility:** Use semantic labels, adequate contrast, scalable text where practical, non-color error cues, and keyboard/switch/TalkBack review. The dense 9×9 grid creates a touch-target trade-off on narrow phones; test a sequential/accessibility-friendly cell navigation path.
- **NFR-07 Maintainability:** Keep UI, game rules, and persistence boundaries explicit; avoid unnecessary frameworks and duplicated state.
- **NFR-08 Compatibility:** Final minimum/target SDK and dependency versions are undecided until Android Studio/SDK availability and course constraints are confirmed.

## 6. Screen inventory and navigation

Detailed layouts and component states are in [`UX_DESIGN.md`](UX_DESIGN.md). Proposed screens: Home, Difficulty Selection, Game, Game Result, Statistics/History, and Settings. Primary flow: Home → Difficulty Selection → Game → Game Result → Home. Home can also continue a saved game and open History or Settings. Game offers pause/resume and an exit confirmation if a save is not current.

## 7. Gameplay rules

- Board is exactly 9 rows × 9 columns; digits are 1–9; zero denotes an empty cell internally only.
- Every row, column, and aligned 3×3 box contains no repeated non-empty digit.
- A generated puzzle has at least one solution and exactly one solution.
- Givens are immutable. Player entries may be temporarily conflicting; the UI reports conflicts instead of silently changing other cells.
- Completion means all 81 cells equal the unique solution. Merely filling every cell is not sufficient.
- A note is a candidate annotation and does not count as a cell value or completion.
- Difficulty is based on a solver effort/profile, not solely on the number of removed clues. The exact thresholds are provisional and calibrated against a curated puzzle set in M02.

## 8. Game lifecycle

Proposed states: `Generating → Ready/Playing ↔ Paused → Completed`, with `Error` for recoverable generation/storage failures. A game session stores puzzle, solution, givens, mutable values, notes, selected cell, difficulty, elapsed active time, undo history, and status. Backgrounding pauses time and triggers snapshot persistence. On process recreation, reconstruct from the last valid snapshot in a paused state; resume only after the player explicitly continues. Starting a new game while one is active must offer continue, discard, or replace choices.

## 9. Error handling

- Invalid board shape/value: reject at model boundary and return a typed validation error; do not crash or partially mutate.
- Conflicting entry: keep the entry visible and identify all involved cells; offer erase/undo.
- No selected/editable cell: number-pad commands are disabled or explain why.
- Generation limit/cancellation: return a typed failure and offer retry; never display an unverified puzzle as valid.
- Persistence failure: retain current in-memory play, show a concise save warning, and retry at a later safe point.
- Missing/corrupt saved session: discard only the unreadable session record after safe recovery, retain history/settings where possible, and offer a new game.
- Empty history/statistics: show an informative empty state.

## 10. Acceptance criteria for the proposed release

- **AC-01:** A player can start and finish a unique-solution 9×9 game offline.
- **AC-02:** Given cells cannot be changed; player values, notes, undo, erase, and hints follow their documented rules.
- **AC-03:** Duplicate constraints are identified; completion is accepted only against the solution.
- **AC-04:** Pause, background, process recreation, and restore do not add unintended timer time or lose committed gameplay state.
- **AC-05:** History, statistics, and settings are derived/stored locally and behave coherently when empty or unavailable.
- **AC-06:** Core screens work in light/dark themes, compact/expanded layouts, and a TalkBack review without relying on color alone.
- **AC-07:** M06 automated tests and manual QA cover the traceability matrix in [`TEST_STRATEGY.md`](TEST_STRATEGY.md); all claims are backed by recorded test output.

## 11. Requirement traceability

`FR-*` are stable requirement IDs. Proposed tests use `UT-*` / `UI-*` IDs in [`TEST_STRATEGY.md`](TEST_STRATEGY.md). Milestone ownership is in [`ROADMAP.md`](ROADMAP.md). A later implementation should link these IDs from test names or test documentation and update this document when scope changes.
