# Sudoku Puzzle Game — Architecture (M11)

**Status:** M11 adds a forward-only attempt ledger, local progression and tutorial persistence to the M08/M09/M10 architecture. This is an internal project design, not an instructor-issued architecture requirement.

## Modules and ownership

- `:sudoku-engine` is pure Kotlin/JVM: boards, rules, solver, generator, difficulty proxy, candidate checks and hints. It has no Android, Compose, Activity, ViewModel, Room or DataStore dependency.
- `:app` owns the Activity, Compose UI, Navigation Compose, ViewModels, game-session integration, Room, DataStore, repository implementations and Android tests.
- An application-scoped container constructs one database, one `RoomGameRepository`, one `DataStoreSettingsRepository`, and factories for the gameplay, history and statistics ViewModels. No dependency-injection framework, backend or networking is used.

## State and data flow

`GameSession` in the Activity-scoped `GameViewModel` is the sole live gameplay state. The ViewModel emits immutable `GameUiState` through `StateFlow`; Composables render it and send events. Compose does not maintain a second mutable Sudoku board.

```text
Game UI event → GameViewModel → immutable GameSession → StateFlow → Game UI
                                      │
                                      └── ordered repository writes → Room

Room history/statistics Flow → dedicated ViewModel → immutable UI state → Compose
DataStore preference Flow ────────────────────────────────────────────────→ Compose theme/gameboard
```

Room is the last committed durable snapshot, not a competing live state. The gameplay ViewModel serializes install, snapshot, completion and discard operations through one FIFO coroutine actor. History and Statistics ViewModels collect read-only repository flows. Preferences are collected from DataStore and applied to theme and highlight rendering. Feedback toggles alter display only; move validation and completion rules remain unchanged.

## Room schema

Database: `sudoku_local.db`, version 4. Exported schemas: `app/schemas/dev.tien.sudoku.data.room.SudokuDatabase/{1,2,3,4}.json`. Migration 1→2 adds `modeId`, mode-specific active-game configuration, and score. Migration 2→3 adds active redo state and `scoreCalculated`. Migration 3→4 adds progression tables and history reward fields; existing active rows become in-progress attempts while terminal history is deliberately not backfilled. Existing active and history rows default to `CLASSIC`. Legacy numeric scores are retained but marked uncalculated, so UI reports them as unavailable instead of treating legacy zero as a real score.

```text
ActiveGameEntity (sessionId PK)
       1
       └────── * ActiveGameUndoEntity (sessionId + stepIndex PK, FK ON DELETE CASCADE)

GameHistoryEntity (sessionId PK; terminal outcomes, including failure reason and mode)
```

M08 adds `modeId`, `dailyUtcDate`, `timeLimitMillis` and `mistakeLimit` to the active snapshot. GameSession remains the single live source of truth and carries a validated `GameModeConfig`; Room restores that configuration as paused. The existing idempotent terminal-result transaction stores a completed or failed run once under the stable session ID and retires the active row. Aggregate statistics filter to `status = 'COMPLETED'`, while History may show failed Time Attack and Survival runs as ended results.

`GameModeScoring` computes a deterministic score for completed sessions: base points are 1,000/1,500/2,000 for EASY/MEDIUM/HARD; subtract 50 per mistake and 100 per hint; add 250 for Daily, 100 for Survival, 50 for Training, and 10 per remaining active-time second for Time Attack. Zen and Classic have no mode bonus. Scores are clamped at zero and failed runs score zero. The score is stored in Room so history does not depend on future scoring-rule changes.

Daily seeds use FNV-1a 64 over generator version, ISO UTC date and difficulty, then feed the existing seeded engine. A restored Daily game retains its original UTC date and seed; it is not regenerated at midnight.

The active row stores session ID, puzzle identity, difficulty and seed, original givens, solution, current values, candidate notes, selection, input mode, active elapsed time, mistake/hint counters, paused status, timestamps, snapshot schema version, revision, mode configuration and redo snapshots. Undo rows hold at most 100 prior board/note/selection/input-mode states without copying the puzzle definition. Undo and redo restore board and note state; mistake/hint totals and elapsed play time are historical and are not rewound.

Board strings contain exactly 81 digits, with zero meaning empty. Notes contain 81 three-character hexadecimal masks. Selected cells use indexes 0–80. History rows store only session ID, puzzle identity, difficulty, completed status, active duration, mistake/hint counts and completion timestamp. A unique session primary key supports idempotent result insertion.

History SQL orders by completion time descending and session ID descending as a stable tie-breaker. The filtered query applies difficulty in SQL. Aggregate queries use `COUNT`, `SUM`, `AVG` and `MIN` to derive total completions, completion counts by difficulty, average/best times, total active time, and average/total mistakes and hints. Only completed results contribute. Missing difficulty groups remain absent from the model and display as zero games with unavailable time values; the UI does not invent a best time.

Abandonment removes the active row and does not add a history result. The app offers no destructive history deletion action. Room migration policy is explicit: increment database version, keep/export each schema, write and test migrations; do not use destructive fallback.

## Repository and mapping

`GameRepository` is the small app-facing boundary. `RoomGameRepository` contains Room operations and maps entities into domain results. `GameEntityMapper` validates board lengths/values, puzzle identity and unique solution, givens, notes, enums, timestamps, counters, undo ordering and snapshot version. Restore reads active and undo rows transactionally and verifies the puzzle on a background dispatcher. An invalid or unsupported snapshot is reported and retained for explicit discard; it is never silently replaced with a newly generated puzzle.

Room work uses IO dispatchers and transactions. The engine remains unaware of database classes. `HistoryViewModel` exposes loading/data/error plus a difficulty filter and retry. `StatisticsViewModel` exposes loading/data/error plus retry. Neither stores a second persistent dataset; their UI state is a presentation of the repository’s current Flow query.

## Autosave, ordering and recovery

Accepted game mutations enqueue a full immutable session snapshot: number entry, erase, notes, undo, hints, mistakes, selection, input mode, restart, pause and background transitions. New games enqueue install. UI shows saving/error state; on failure the in-memory session remains playable and offers retry. The save indicator means writes are queued or executing; it clears after the current queue drains successfully.

**M06 persistence hardening:**

- Mutation/pause/background actions enqueue a save immediately. Timer state checkpoints every 15 seconds; timer display updates every second without database writes.
- The ViewModel actor uses a 32-entry FIFO channel. Queued Save snapshots for the same session coalesce in one slot to the latest full session snapshot. One request currently in flight, one latest failed request and one critical overflow operation are bounded separately. Critical install, completion, abandon and invalid-save discard operations are not coalesced or dropped.
- If a critical action arrives while the channel is full, older queued operations drain first, then the critical action runs as an ordering barrier. A queue-pressure overflow can recover automatically after drain. A real storage failure remains visible and requires explicit retry; failed completion does not navigate to results.
- Queue capacity bounds memory, not storage latency. There is no maximum queue delay or strict elapsed-time loss bound: an abrupt process stop may discard unacknowledged work, and timer checkpoints can wait behind prior storage operations. The 15-second checkpoint is a scheduling interval, not a maximum data-loss guarantee.
- A successful Room transaction is the point at which a snapshot is durably committed at the application/database layer. A UI mutation is not synchronous fsync acknowledgement.
- Abrupt process/device termination can cancel an active writer and discard queued work; SQLite transaction atomicity preserves the last committed transaction, but not unacknowledged UI state. No zero-loss or fixed time-window claim is made.
- Room increments the active row’s revision on update but does not compare an incoming revision. Same-session ordering relies on the single ViewModel FIFO. Session IDs reject writes for a replaced or completed session. Multiple processes or concurrent writer instances would require optimistic revision checks.
- A failed load blocks new-game replacement until retry or explicit invalid-save discard. A corrupt snapshot is retained until the player chooses discard.
- Generation runs on a cancellable worker. Failed or cancelled replacement generation restores the former paused in-memory session. Room installs a generated replacement by deleting the old active row and inserting the new row in one transaction. If installation fails, the prior committed row remains, while the new live session shows a save error and is not durable until retry succeeds.

The game is restored paused. Downtime is excluded from elapsed play time. Undo snapshots and counters restore with the board; a new puzzle is not regenerated after process restart.

## Completion consistency

Completion uses one Room transaction: insert the result keyed by stable session ID, then delete the matching active session. Repeated completion returns `AlreadyRecorded` and cannot create a duplicate. A transaction failure rolls both database operations back; the in-memory session remains completed, the result destination is not opened, and the Game screen provides a retry action. A stale save cannot recreate a completed session because it updates only a matching existing active row.

## Preferences DataStore

One application-scoped Preferences DataStore stores:

| Preference | Default | Actual effect |
|---|---:|---|
| Theme mode | System | Controls brightness for adaptive palettes; the two Classic palettes pin light or dark appearance. |
| Visual palette | Classic Light | Selects Classic Light/Dark, Ocean, Forest, Warm Paper or High Contrast roles. |
| Show error feedback | On | Displays row/column/region conflicts and solution mismatches. Does not alter validation or victory. |
| Highlight related cells | On | Highlights selected row, column and 3×3 region. |
| Highlight matching numbers | On | Highlights other cells containing the selected digit. |
| Show automatic candidates | Off | Shows currently legal candidates in empty cells that have no manual pencil notes. |
| Clean invalid notes automatically | On | Removes newly illegal pencil marks after a value is entered; undo/redo restore exact note snapshots. |
| Sound effects | Off | Plays short synthesized local cues from a SoundPool for semantic game events. |
| Vibration | Off | Uses Compose platform haptic feedback for selected game events. |
| Reduced motion | Off | Disables optional cell/progress/navigation transitions and victory particle motion. |

Missing/invalid values use safe defaults. Read errors surface a visible error with defaults; write errors are returned to the Settings UI.

## M09 advanced gameplay

`GameSession` remains immutable and authoritative. Its bounded undo and redo stacks each retain at most 100 board/note/selection/input-mode snapshots. Undo transfers the current snapshot to redo; a new mutation after undo clears the redo branch. Neither direction rewinds elapsed time, mistake totals or hint totals. Session snapshots and Room mapping preserve both stacks; restored games remain paused and enable redo only after Resume.

Candidate sets are calculated from the current board through the pure engine validator. Automatic candidates are a display-only preference when a cell has no manual notes. Optional cleanup intersects stored manual notes with legal candidates after values/hints; note state remains reversible with undo/redo.

`LogicalHintAdvisor` runs in the engine module and only analyzes locally conflict-free boards. It returns Naked Single, Hidden Single and Naked Pair deductions with target/involved cells, digits or eliminations and a rule-based explanation. The ViewModel suppresses logical advice if any player value conflicts with the known unique solution; it instead labels the fallback as solution-based. Naked Pair currently explains candidate elimination without silently editing the player's board. Logical hints that place a digit are undoable; informational Pair hints increment the persistent hint counter but do not create a fake board-mutation entry.

Game UI derives remaining-digit counts, correct-entry progress and complete row/column/box counts from the current immutable board. Semantic `GameplayFeedback` events are emitted by state transitions and collected in Navigation Compose. `GameplayFeedbackPlayer` maps them to optional audio/haptics; Compose animates cell feedback, progress and finite result celebration from current state. Effects do not run from recomposition. A saveable result flag avoids replaying the victory effect after normal recomposition or rotation. Reduced Motion turns off optional movement.

The M10 design token and color role details are in `docs/DESIGN_SYSTEM.md`. Audio files in `app/src/main/res/raw` are original short generated tones. A single composition-scoped `SoundPool` is released on disposal. Hardware playback, haptics, animation frame pacing and contrast have not been device verified.

## M11 progression and tutorial

`game_attempt` is the denominator source for new win rate and mode/difficulty attempts. It starts only after a successfully generated game is installed. The terminal state update, history insert, XP award, optional Daily completion row, achievement progress refresh and active-session retirement occur in one Room transaction. Stable session IDs and `game_history.sessionId` prevent duplicate rewards. Abandoned attempts are retained in the denominator and are not wins. Legacy terminal history is intentionally excluded from this new denominator.

`player_profile` stores one local XP total. `ProgressionRules` defines deterministic mode/difficulty rewards, saturating XP addition, overflow-safe level thresholds and UTC streak calculation. `achievement_progress` retains progress and first unlock time for the 17 defined achievements. `daily_completion` is unique by UTC date and difficulty and also has a unique session ID; it makes the first daily bonus idempotent. `tutorial_progress` stores monotonic checkpoints and completion for the guided basics tutorial.

`ProgressionRepository` is implemented by the existing Room repository and exposes a Flow combining profile, attempt, daily, achievement and tutorial data. `ProgressionViewModel` owns the presentation StateFlow and emits one-shot achievement/level-up notices. Home navigates to the profile/progression gallery; guided tutorial checkpoints use a suspend repository call and are confirmed only after persistence succeeds. Statistics derives tracked rates and activity from the attempt ledger, while completed duration records continue to include pre-v4 history. History filtering by difficulty and mode and sorting are presentation filters over Room's chronological Flow.

The five Training lessons use sample boards checked by engine board validation and logical advisor behavior. Naked Pair guidance marks both pair cells and the affected cell; the hint UI carries the involved-cell set as ephemeral presentation state. It does not mutate cells during a pair elimination explanation.

Migration policy remains additive and explicit. Schemas 1–4 are retained. Migration 3→4 preserves the existing active/history tables, creates five progression tables and indexes, seeds a zero-valued profile only, and copies active snapshots to `IN_PROGRESS`. It invents no prior attempts, XP, achievements, tutorial records or win rates. Migration tests are instrumentation sources and must actually run on Android before migration behavior is claimed as runtime-verified.

## Navigation and screens

Navigation Compose routes cover Home, Difficulty, Game, Result, History, Statistics, Settings and Help. The Activity-scoped GameViewModel preserves active gameplay across destinations and configuration changes. Completion effects are handled once per session. History/Statistics screen ViewModels are scoped to their navigation entries. Result links directly to History and Statistics. Back from Help opened by Settings returns to Settings.

The Home screen displays actual current session difficulty, filled cells and active time when available. History is a read-only LazyColumn with stable session keys, date/time/result details, difficulty chips, and loading/empty/error/retry states. Statistics show persisted completed-game aggregates. Settings controls change real behavior. Help describes rules and game actions. No primary destination is a placeholder.

## Accessibility and responsive layout

Each Sudoku cell exposes row, column, value, given/editable, selection, conflict, mismatch and note semantics. Game action controls have accessible labels. Support screens scroll vertically. Game UI uses a compact square grid on narrow portrait screens and places controls beside the board on wide screens. A 9×9 board imposes a small-cell constraint on narrow phones, especially with large system fonts; actual device/TalkBack testing is still required.

## Verification boundary

M11 JVM tests/build/lint pass, and the M12 instrumentation APK compiles. Connected instrumentation, actual migrations, process-death restoration, Room transaction behavior, on-disk DataStore behavior, app launch, visual quality, adaptive layout, TalkBack, audio/haptics and offline operation are not runtime verified. ADB could not create its local listener in the restricted worker. The owner-run procedure is `docs/M12_DEVICE_RUNBOOK.md`; these remain M12 acceptance obligations.

## Tiếng Việt — Giải thích để bảo vệ

GameViewModel giữ `GameSession` đang chơi; Compose quan sát `StateFlow` rồi gửi sự kiện, không tự tạo bàn Sudoku thứ hai. Undo/Redo lưu tối đa 100 snapshot gồm bàn và ghi chú; bộ đếm lỗi, gợi ý và thời gian không bị hoàn lại. `LogicalHintAdvisor` tách suy luận khỏi UI: Naked Single, Hidden Single và Naked Pair đều nêu ô liên quan và lý do; khi bảng có số người chơi điền sai, ứng dụng ghi rõ đó là gợi ý dựa trên lời giải. Room v3 lưu cả redo và phân biệt điểm cũ chưa tính với điểm thật. Migration 2→3 giữ dữ liệu và để điểm lịch sử ở trạng thái chưa xác định. Các phép migration/Room/DataStore thực tế vẫn cần chạy connected trên thiết bị.
