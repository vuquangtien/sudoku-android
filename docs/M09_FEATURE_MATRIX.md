# M08–M09 Feature Matrix

Status labels describe code and host-side evidence. Device behavior remains unverified until connected instrumentation and manual QA are run.

| Feature | Mode / shared rule | Source of truth | Persistence | Host evidence | Runtime status |
|---|---|---|---|---|---|
| Classic | Standard Sudoku; no mode-specific timer/strike rule | `GameSession` | Active snapshot and terminal history | Existing M08 mode tests | Not device-verified |
| Daily Challenge | Seeded by generator version + UTC date + difficulty; UI identifies UTC reset | `GameModeConfig` and generator seed | Saved date/config retained on restore | Seed/config tests | Not device-verified |
| Time Attack | Active monotonic countdown; expiry fails the run | `GameSession.elapsedActiveTimeAt` | Elapsed time and time limit in active/result records | Exact-boundary and terminal tests | Not device-verified |
| Zen | Does not add mismatch strikes; conflicts/completion rules remain | `GameSession` | Mode and counters saved | Mode tests | Not device-verified |
| Survival | Fails at configured mismatch threshold | `GameSession.failIfMistakeLimitReached` | Failure stored once by session ID | JVM mode test + ViewModel idempotency test | Actual Room transaction not run |
| Training | Guides candidate inspection, note entry and solving steps | `GameSession.trainingGuidance` | Mode restored with active game | Session/UI source compile | Not device-verified |
| Bounded Undo/Redo | Stores board, notes, selection and input mode; each stack max 100 | `GameSession` | Undo rows + active redo snapshot, Room v3 | JVM, mapper, and compiled Room round-trip tests | Room instrumentation not run |
| Smart candidates | Legal candidate calculation; automatic display is optional | Engine validator + session board | Preference saved; candidates derive after restore | JVM candidate tests and compiled DataStore test | Not device-verified |
| Invalid-note cleanup | Setting controls cleanup after value/hint; reversible | `GameSession` note masks | Note masks in snapshot and history | JVM tests | Not device-verified |
| Logical hints | Naked Single, Hidden Single, Naked Pair explanations; unsafe board falls back to explicit solution hint | `LogicalHintAdvisor` and unique solution | Hint counter and resulting board saved | Engine/app JVM tests | Explanation rendering not device-reviewed |
| Feedback and status | Remaining digits, correct-entry progress, complete rows/columns/boxes, mode metrics | Derived from immutable session | No duplicate UI persistence | JVM state rules / APK build | Visuals not device-reviewed |
| Personal best | Compare result with prior completed games having the same mode and difficulty; exclude current session and failed runs | Actual Room history query in Result route | Pure helper tests cover filtering and absent baseline | Not device-verified |
| Score provenance | Current results marked calculated; migrated score values remain unchanged but unknown | Room history row | `scoreCalculated` column | Migration tests compile | Migration execution not run |

## M09 Room v2 → v3 migration

Schema 3 adds:

- `active_game.redoHistory TEXT NOT NULL DEFAULT ''` for existing sessions, preserving all v2 active-game data.
- `game_history.scoreCalculated INTEGER NOT NULL DEFAULT 0`; existing score integers remain as stored, but are not displayed as calculated values.

`MIGRATION_1_2` remains registered. There is no destructive fallback. Schema exports 1, 2 and 3 are kept in `app/schemas/dev.tien.sudoku.data.room.SudokuDatabase/`.

## Score policy

A legacy stored score of `0` is ambiguous: it could be a genuine calculated result or a default inserted by an earlier migration. M09 does not infer or fabricate historical scoring. Only results created by the current mapper set `scoreCalculated=true`; otherwise the UI presents score as unavailable.
