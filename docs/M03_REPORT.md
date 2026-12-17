# M03 Report — Core Gameplay & Android UI

**Milestone result:** Build and automated-test acceptance criteria met. This report does not claim on-device runtime, visual, or TalkBack verification.

## Executive summary

Integrated the pure Kotlin Sudoku engine into a playable Compose flow: Home → difficulty selection → asynchronously generated puzzle → interactive game → result. The in-memory `GameSession` is the single gameplay source of truth; `GameViewModel` publishes it through `StateFlow`, handles events, coordinates cancellable generation and a monotonic timer, and emits completion navigation once. Notes, undo, erase, hints, pause/resume, clue protection, conflict feedback, restart and replacement confirmation are implemented.

The existing engine was not modified. Its 48 unit tests remain green. The app has 18 passing JVM tests, three Compose instrumentation scenarios that compile, a debug APK, and a lint run with zero errors. No Android device was attached, so connected tests, launch, appearance and accessibility behavior remain **NOT RUN**.

## Repository and preserved baseline

- Independent project and Git root: `/home/tien/sudoku-android`.
- The parent Git repository was not modified. No push or external publication occurred.
- Existing dependency/toolchain versions were retained: JDK 25 runtime, Gradle 9.7.0, AGP 9.3.1, Kotlin and Compose Compiler plugin 2.4.21, Compose BOM 2026.09.00, SDK API 37.0, Build Tools 36.0.0, bytecode target 17, minSdk 26, targetSdk 37.
- Provisional application ID remains `dev.tien.sudoku`.
- No backend, account, ads, paid service or internet permission was added. Gameplay and generation are offline.
- The existing M02 experiment CSV is unchanged; SHA-256: `788f733c3332ad7c4b56591940926bdd6396e7b286861e67ef73b0ec7ae163ef`.

## Screens and behavior

| Screen | M03 behavior |
|---|---|
| Home | Start a game, continue the in-memory game, or visit Statistics and Settings. |
| Difficulty | Select Easy, Medium or Hard. Labels describe the implemented solver profile, not human-calibrated difficulty. Selecting a level requests a real generated puzzle. |
| Game | Interactive 9×9 board, region boundaries, row/column/region and matching-digit highlights, number pad, notes, undo, erase, hint, timer, mistake count, pause, restart and back-to-home. |
| Pause | Explicit paused state and stopped timer; Resume continues the same session. The puzzle is obscured by a dialog. |
| Result | Completion, requested difficulty, active time, mistakes and hints; actions start another puzzle or return Home. No history is fabricated. |
| Statistics / Settings | Destinations exist and explain that persistent history/settings are not yet available. The app follows the Android light/dark theme. |

On Home, choosing a new difficulty while an unfinished game exists pauses the current game and asks before replacing it. Returning Home retains the session in memory, and Continue resumes it. Process death/relaunch recovery is not implemented.

## State, gameplay and architecture

- **Session:** `GameSession` is an immutable app-layer aggregate containing the puzzle and solution, requested/assessed difficulty, player board, selected cell, input mode, per-cell note masks, active-time state, counters, bounded undo snapshots and status. Engine `SudokuBoard` values are immutable; note collections are copied. Givens are checked by the engine for every move, erase and hint.
- **State flow:** The Activity-scoped `GameViewModel` is the event boundary and exposes one `StateFlow<GameUiState>`. Composables render state and dispatch `GameEvent`; they do not keep a second mutable board. State survives Navigation Compose destination changes and ordinary Activity configuration changes.
- **Generation:** `EngineGamePuzzleGenerator` runs on an injected worker dispatcher (production: `Dispatchers.Default`). Its engine cancellation predicate observes the requesting coroutine. New requests cancel prior jobs; request IDs reject stale results. Typed generation failure is shown with Retry. No different difficulty is substituted.
- **Moves and feedback:** Rule conflicts (row, column or region) are distinct from entries that differ from the known solution. The default policy compares with the stored solution. Conflict cells show an exclamation mark and solution mismatches a question mark, in addition to color and accessibility text. Mistakes count once each time a changed value is entered that differs from the solution; selecting or recomposing does not change the count. Replacing one wrong value with another wrong value counts another changed wrong entry. No arbitrary game-over limit is applied.
- **Notes and undo:** Notes are free pencil marks for digits 1–9 in empty editable cells; they are not automatically removed from peers. Entering a value or hint clears notes in that cell. Value-mode erase clears the selected editable value and notes; Notes-mode erase clears notes only. Undo restores the previous board, notes, selection and input mode; compound changes are one undo action and history is capped at 100. Mistake and hint totals are historical and do not rewind. The timer never rewinds.
- **Hints and completion:** A hint writes a solution-consistent value to the selected eligible cell, or chooses an eligible cell when selection is absent, given, or already correct. An incorrect selected entry is replaced. The hint increments the historical counter and is undoable unless completion has occurred. Completion requires the engine's solution-consistent completion check; it stops the timer, blocks further moves and emits one result effect.
- **Timer/lifecycle:** `SystemClock.elapsedRealtime` is wrapped by an injectable monotonic clock. A single ViewModel job refreshes visible time, but displayed elapsed time is calculated from monotonic timestamps rather than accumulated delay ticks. Pause, Android `ON_STOP` and completion stop the active interval. Configuration changes do not pause; the Activity-scoped ViewModel keeps the timer/session. Process-death restoration is explicitly out of scope until M04.
- **Navigation:** Destinations are Home, Difficulty, Game, Result, Statistics and Settings. The ViewModel outlives destination changes. A buffered completion effect carries session identity and is accepted only while that same session is completed, preventing duplicate result destinations. Back from the active game pauses and returns Home.

## Accessibility and layout

Cells announce row, column, value/empty state, given/editable state, selection, conflict and solution mismatch; selection is also exposed as a semantic property. Action and number controls have labels, and visual error feedback includes `!`/`?` text so color is not the only signal. The board adapts between a narrow stacked layout and a wider board-plus-controls layout. On narrow phones the 9×9 cells are necessarily compact; number and action controls retain touch heights of at least 50dp. Actual screen appearance, font scaling, TalkBack traversal and device touch usability were not verified because no device/emulator was run.

## Verification evidence

Commands were run sequentially from `/home/tien/sudoku-android` with JDK 25, Android SDK API 37.0, and `--no-daemon --max-workers=2`. The build host used its memory-conscious Gradle configuration. Exit codes below are actual command results.

| Command | Exit | Result | Gradle duration |
|---|---:|---|---:|
| `./gradlew :sudoku-engine:test --no-daemon --max-workers=2` | 0 | 48 passed, 0 failed, 0 skipped | 11 s |
| `./gradlew :app:testDebugUnitTest --no-daemon --max-workers=2` | 0 | 18 passed, 0 failed, 0 skipped | 20 s |
| `./gradlew :app:assembleDebug --no-daemon --max-workers=2` | 0 | Debug APK packaged | 13 s |
| `./gradlew :app:lintDebug --no-daemon --max-workers=2` | 0 | 0 errors; 5 version-update warnings | 33 s |
| `./gradlew :app:assembleDebugAndroidTest --no-daemon --max-workers=2` | 0 | Instrumentation APK compiled; 3 scenarios in source | 11 s |

Lint warnings are suggestions to update pinned Gradle, AGP, Kotlin plugins and Compose BOM. They were retained to preserve the verified version matrix; there are no lint errors. JUnit XML reports are under `sudoku-engine/build/test-results/test/` and `app/build/test-results/testDebugUnitTest/`.

App tests cover session immutability, clue protection, conflicts versus solution mismatch, note/erase/undo behavior, hints, completion, counters, timer, replacement confirmation, generation success/failure/retry/cancellation, difficulty mismatch rejection, repeated start prevention and single result effect. The instrumentation source has three scenarios for input and pause/continue, Statistics/Settings navigation, and one-blank completion/result. Instrumentation execution is **NOT RUN**.

### Holdout generation check

The existing engine algorithms, generation policy and difficulty thresholds were not changed, so the canonical M02 experiment was not rerun. The separate one-pass holdout used seeds 1000–1009 for each requested level (10 attempts per level, 30 total), the existing configuration with 32 max attempts and 100,000-node generation/rating/uniqueness budgets, plus an independent output audit that counts solutions up to two and reassesses difficulty. Failed attempts remain in the denominator. The engine runner succeeded and wrote [`../reports/m03/engine-holdout.csv`](../reports/m03/engine-holdout.csv), SHA-256 `3179a980c084b983ffecbb771d9e31c69b36dcc486c3f7ce59167ec52bad887d`.

| Requested profile | Attempted | Successful | Success rate | Invalid / non-unique / mismatch | Duplicate | Median ms | p95 ms* | Maximum ms | Failures |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| EASY | 10 | 10 | 100% | 0 | 0 | 6.840 | 44.117 | 44.117 | 0 |
| MEDIUM | 10 | 10 | 100% | 0 | 0 | 21.381 | 91.653 | 91.653 | 0 |
| HARD | 10 | 10 | 100% | 0 | 0 | 27.876 | 199.022 | 199.022 | 0 |
| **Total** | **30** | **30** | **100%** | **0** | **0** | — | — | — | **0** |

All returned puzzles independently checked as valid, unique and consistent with the requested algorithmic profile. This is evidence for this holdout only; it is not a universal generation guarantee, a human difficulty study, or Android-device performance evidence. `p95` uses nearest-rank over ten samples per difficulty, so it equals the maximum observed sample in each group.

## APK and runtime status

- APK: `app/build/outputs/apk/debug/app-debug.apk`
- Size: 12,518,543 bytes
- SHA-256: `15be03173a18be038b8f6418723f6804e1f892f07a572d58697687010fa8573e`
- `aapt dump badging` verified application ID `dev.tien.sudoku`, version `0.1.0`, minSdk 26 and targetSdk 37.
- `adb devices -l` reported no attached device. No emulator was launched. App install/launch, real-device gameplay, screenshots and connected instrumentation are **NOT RUN**. Compilation is not runtime proof.
- M01 on-device runtime verification remains outstanding and is mandatory before final delivery in M06.

## Files and source inventory

M03 added the session and generator adapter, implemented the ViewModel and Compose screens/navigation, added app session/ViewModel/UI tests and the engine holdout runner, and updated README, architecture, course traceability, UX, test strategy and engine guide. Statistics, settings and process-death restoration remain placeholders/future work; Room, DataStore, history and persistent statistics were not introduced in M03.

The source/build configuration checksum inventory is [`../reports/m03/source-checksums.sha256`](../reports/m03/source-checksums.sha256) with 56 entries; its SHA-256 is `c32a10a151c62193414ae25470b616688917956120ab0e7fe4fecd5269187aaf`. It covers app and engine source/tests, project build scripts, wrapper properties/JAR, version catalog, README and `.gitignore`; it excludes generated build outputs and machine-local `local.properties`.

The project owner requested a controlled local recovery checkpoint after the M03 build/test gate. This delivery is captured in one local Git commit in the isolated project root; nothing was pushed. The checkpoint records the M03 candidate source and does not imply that runtime playability has been verified. On-device confirmation remains outstanding.

## Defense explanation (Tiếng Việt)

Ở M03, giao diện Compose chỉ vẽ trạng thái và gửi sự kiện; `GameViewModel` xử lý sự kiện rồi phát `GameUiState` qua `StateFlow`. `GameSession` giữ duy nhất bàn chơi, ghi chú, ô đang chọn, bộ đếm, thời gian và lịch sử undo, nên UI không có bản bàn thứ hai để bị lệch. Tạo đề chạy trong coroutine nền, có hủy tác vụ và kiểm tra mã yêu cầu để bỏ kết quả cũ. Đồng hồ dùng thời gian monotonic, dừng khi pause hoặc app xuống nền; các thao tác Undo không làm lùi thời gian hay bộ đếm hỗ trợ. Phần lưu lịch sử, cài đặt và phục hồi sau khi hệ điều hành đóng tiến trình sẽ làm ở M04/M05. Các test/build đã chạy thành công, nhưng chưa có thiết bị Android để xác nhận giao diện và thao tác ngoài đời.

## Proposed M04 integration

Add Room-backed current-game and completed-game storage plus DataStore-backed settings behind small repository interfaces. Store a versioned snapshot including puzzle, solution, current board, notes, difficulty, elapsed duration, counters and completion state; restore active play paused. Validate snapshots before constructing a session, test transaction/migration/corruption paths, and add a settings flow without changing gameplay behavior. Preserve the M06 device/runtime verification obligation.
