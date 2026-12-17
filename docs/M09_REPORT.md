# M09 — Advanced Gameplay & Persistence Report

**Status:** M09 host-side implementation complete; submitted for Director review. Android runtime and connected storage tests remain unverified. M08 remains `M08_PARTIAL` until the outstanding device verification is done.

## Summary

Implemented bounded Undo/Redo, configurable smart-note behavior, explainable logical hints, gameplay progress feedback, personal-best comparison and Room migration v2→v3. The six M08 modes continue to use one shared `GameSession` and Sudoku engine. No generator, mode rules, dependency versions or M08 experiment files were changed.

## Feature behavior

- **Undo/Redo:** each stack is capped at 100 immutable snapshots. A snapshot contains board, notes, selection and input mode. Undo transfers the previous current state to Redo; making a new move after Undo clears that redo branch. Mistake count, hint count and elapsed time do not rewind. A restored session is paused, so gameplay actions including Redo are enabled only after Resume. Given cells remain protected.
- **Smart notes:** legal candidates come from the engine's current-board candidate calculation. Optional automatic candidates display legal values where no manual notes exist. The DataStore preference `autoRemoveInvalidNotes` defaults to `true`; after a value/hint, stored notes are intersected with the new legal candidate set. Undo/Redo restore the exact note snapshot. Automatic candidates are display-only and do not enable Erase.
- **Hints:** `LogicalHintAdvisor` is pure Kotlin/JVM. It supports Naked Single, Hidden Single and Naked Pair elimination. Explanations identify row/column cells and the applicable deduction. Singles can place an answer and the placement is undoable; a Naked Pair explains elimination and does not silently alter the board, but it is counted as a used hint. If any player-entered value differs from the known unique solution, logical analysis is withheld and the user receives an explicitly labelled solution-based hint.
- **Feedback:** Game screen derives remaining digit counts, correct-entry progress, and completed row/column/box counts from the single live session. The result screen compares the current completed run with prior completed runs of the same mode and difficulty, excluding the current session and failed runs. If there is no comparable completed result, it states that this is the first completed run for that mode/difficulty.
- **Training:** selected empty cells display their legal candidates and a short practice objective; note and value modes have different guidance. Hint text supplies the logical explanation or clearly labels solution-based help.
- **Feedback events:** `GameViewModel` emits typed semantic gameplay events for number entry, note toggle, erase, Undo, Redo and hints. M09 drains them without adding sound, vibration or heavy animation; M10 can attach lightweight effects.

## M08 boundary review

- Time Attack expires at `elapsed >= timeLimit`; entering a value, pausing/resuming, and the timer tick all use the same session boundary check. Expired sessions are terminal and ignore further mutation.
- Survival increments a mismatch only for a changed player entry that differs from the verified solution (Zen is exempt). Reaching the configured limit fails and locks the run.
- Daily challenge seed remains deterministic from engine version, UTC date and difficulty. Session restoration retains its mode/date; cancellation occurs before a session is installed or a result is written. An unnecessary extra random-seed consumption before generation was removed.
- `GameViewModel` transitions a live session into terminal persistence once; Room insert uses the stable session ID as an idempotency key. Existing JVM tests cover Survival terminal persistence and repeated completion handling. Actual SQLite transaction behavior is not claimed verified because no device was available.

## Database and migration

Room schema is now version 3.

| Migration | Change | Data treatment |
|---|---|---|
| v1→v2 | M08 mode configuration and score columns | Existing games/results default to Classic. |
| v2→v3 | Add `active_game.redoHistory TEXT NOT NULL DEFAULT ''`; add `game_history.scoreCalculated INTEGER NOT NULL DEFAULT 0` | Existing active/history data and numeric scores are preserved. Legacy scores are flagged unknown. |

All three schema exports are retained under `app/schemas/dev.tien.sudoku.data.room.SudokuDatabase/`. Migrations are registered without destructive fallback. Instrumentation source covers v1→v2→v3 and direct v2→v3, including preservation of a v2 active row and score value. These tests compiled but did not execute without an Android device.

### Historical score interpretation

A legacy numeric zero can mean an earlier default or a genuine zero score. It cannot establish that the previous run's scoring formula was applied. `scoreCalculated` therefore stays false on migrated rows; the Room mapper returns `null` and the History UI does not show a made-up score. Current results set the flag true, including failed results whose actual calculated score is zero.

## Repository and baseline

- Git root: `/home/tien/sudoku-android` (separate from `/home/tien/.git`).
- M08 checkpoint preserved at `525ebd056f587c0544fb09a6c3b5a69866b99c7b` (`Preserve Sudoku M08 candidate`); M09 changes are uncommitted and unstaged.
- No M09 commit or push was created.
- `/var/backups/sudoku-android/SHA256SUMS` was rechecked. The M06 bundle and M06 APK entries both verified `OK`; the backup directory and contents were not altered.
- The M02 generation experiment CSVs and M03 holdout were preserved. Generation policy was not changed, so no generation experiment rerun was applicable.

## Source and tests

Principal changes:

- `sudoku-engine/src/main/kotlin/dev/tien/sudoku/engine/gameplay/LogicalHintAdvisor.kt`
- `app/src/main/java/dev/tien/sudoku/game/GameSession.kt`, `GameSessionSnapshot.kt`
- `app/src/main/java/dev/tien/sudoku/ui/viewmodel/GameViewModel.kt`
- `app/src/main/java/dev/tien/sudoku/ui/screens/GameScreen.kt`, `GameResultScreen.kt`, `SettingsScreen.kt`, `HistoryScreen.kt`
- `app/src/main/java/dev/tien/sudoku/ui/Navigation.kt`
- `app/src/main/java/dev/tien/sudoku/data/PersonalBest.kt`, `GameRepository.kt`
- Room entities, mapper, repository, migration registration and exported schema v3
- JVM and instrumentation tests for redo, candidates, hints, score provenance, migrations, Room restoration and DataStore preferences
- `docs/M09_FEATURE_MATRIX.md`, `docs/M09_REPORT.md`, `docs/ARCHITECTURE.md`, `docs/COURSE_TRACEABILITY.md`, `docs/TEST_STRATEGY.md`, `README.md`

| Command | Result |
|---|---|
| `./gradlew :sudoku-engine:test --no-daemon --max-workers=2` | Exit 0; 51 tests, 0 failures/errors/skips. |
| `./gradlew :app:testDebugUnitTest --no-daemon --max-workers=2` | Exit 0; 49 tests, 0 failures/errors/skips. |
| `./gradlew :app:assembleDebug --no-daemon --max-workers=2` | Exit 0; debug APK produced from current source. |
| `./gradlew :app:lintDebug --no-daemon --max-workers=2` | Exit 0; 0 errors, 5 version-update warnings, 2 informational state-creation hints. |
| `./gradlew :app:assembleDebugAndroidTest --no-daemon --max-workers=2` | Exit 0; Android instrumentation APK compiled. Eleven `@Test` methods are present. |
| `adb devices -l` | Returned no attached devices. `:app:connectedDebugAndroidTest` was NOT RUN. |

`reports/m09/source-checksums.sha256` contains 109 source, test, schema, documentation, wrapper/configuration and preserved M02/M03 experiment entries. The manifest SHA-256 is `d2f19fdb69976a11df91b72fd52ef2dfa38c88ed84ef5bdd337dadd5071c4221`; all entries verified with `sha256sum -c`.

The first sandboxed Gradle invocation could not discover a wildcard IP; the verified host Gradle runs above used the established authorized execution path. Unit-test XML totals were inspected after execution.

## APK candidate

- APK: `/home/tien/sudoku-android/app/build/outputs/apk/debug/app-debug.apk`
- Size: **13,786,761 bytes**
- SHA-256: **`410819bfd66df72f1be54655f72d601aeaf280be5e113eaa5ae86172f13ecd27`**
- Application ID: `dev.tien.sudoku`; version `1` / `0.1.0`; minSdk 26, targetSdk 37.
- `apksigner verify --verbose`: successful; v2 signature verified with the Android debug certificate. This is a debug APK, not a release-signed artifact.
- Instrumentation APK: `/home/tien/sudoku-android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk`, 1,297,572 bytes, SHA-256 `df1772e0ac4441726e7ef90412958ef1b040cb05669e50d058463013e32b9dfc`.
- No screenshot or runtime log was obtained. APK compilation is not launch/runtime evidence.

## Remaining risks and M10 proposal

- No Android device was attached. Installation, launch, gameplay usability, connected Room/DataStore/migration tests, process-death restoration, TalkBack, layout quality and offline runtime remain unverified. Preserve M08/M06 runtime obligations.
- Naked Pair explanation is represented in text and selects its target cell; visual highlighting of every involved cell awaits device review and may be improved in M10.
- App tests use JVM fixtures/fake repositories; they do not prove migrations or transactions run correctly in SQLite.
- Difficulty labels remain engine proxies, not human-calibrated claims.

**Proposed M10:** after Director review, connect the semantic gameplay feedback effects to subtle Compose selection/entry/completion transitions and optional sound/haptics, with reduced-motion/accessibility behavior and device performance validation. Keep the current M09 scope frozen until approved.

## Tiếng Việt — Điểm chính khi bảo vệ

Undo/Redo lưu tối đa 100 trạng thái bàn và ghi chú, nhưng không hoàn lại thời gian, số lỗi hay số gợi ý. Gợi ý Naked Single và Hidden Single chỉ điền khi luật xác định được một chữ số; Naked Pair chỉ giải thích việc loại ứng viên. Khi bảng có đáp án người chơi nhập sai so với lời giải, ứng dụng không giả vờ rằng suy luận logic vẫn hợp lệ mà chuyển sang gợi ý theo lời giải. Migration Room 2→3 giữ game và điểm cũ, bổ sung Redo và cờ xác định điểm có thực sự được tính hay không. Test Android đã biên dịch nhưng chưa chạy trên thiết bị, nên chưa kết luận về SQLite runtime hoặc phục hồi sau process death.
