# M11 Report — Progression, Achievements and Replayability

**Status: M11_PARTIAL** — host implementation/build gate passes; Android runtime and connected-storage verification remain outstanding. M06, M08, M09 and M10 retain their existing PARTIAL statuses.

## Repository and preservation

- Independent Git root: `/home/tien/sudoku-android`.
- M10 checkpoint HEAD before M11: `33da14ba939e53e812df5cb2391e28039eb5e54f` (`Preserve Sudoku M10 visual candidate`).
- M11 changes are uncommitted and remain in the isolated Sudoku repository. No parent repository or remote was changed.
- The approved `/var/backups/sudoku-android/` M06 checkpoint bundle and APK were verified unchanged before M11 work. The separate M10 checkpoint operation was completed before this milestone.
- Canonical M02 generation CSV SHA-256 remains `788f733c3332ad7c4b56591940926bdd6396e7b286861e67ef73b0ec7ae163ef`; M03 holdout CSV remains `3179a980c084b983ffecbb771d9e31c69b36dcc486c3f7ce59167ec52bad887d`. No Sudoku generator algorithm or difficulty thresholds changed, so the experiment was not rerun.
- `git diff --check` completed without whitespace errors. Local SDK configuration remains ignored; no M11 credentials or machine-specific SDK path were added to tracked sources.

## Implemented

### Progression and reward behavior

- Added Room-backed local profile XP and level progress.
- XP by difficulty: Easy 25, Medium 40, Hard 60. Mode rewards: Classic 0, Daily +10, Time Attack +15, Zen 0, Survival +20, Training +5. First completed Daily challenge for the same UTC date and difficulty adds a one-time +25 bonus. Replaying the same date/difficulty creates an attempt and earns base XP, but the unique daily key prevents another bonus.
- Level `n` starts at `50 × (n−1) × n` total XP; successive level costs are `100 × n`. BigInteger threshold comparisons and saturating XP addition avoid overflow at large values.
- Completion result, attempt status, XP, optional daily record/bonus, achievement progress refresh and active-session retirement are one Room transaction. A stable session ID and unique history row prevent duplicate XP. A canceled/failed generation creates no attempt because an attempt is inserted only after successful game installation.

### Achievements and Daily Challenge

- Added 17 achievements with conditions/progress derived from tracked attempts, daily completion rows and tutorial progress. No v3 history is backfilled into XP, win-rate attempts or achievement unlocks.
- Added level-up and achievement unlock snackbar notices when the running application observes a new unlock. Previously earned achievements remain visible after relaunch without replaying a stale notification.
- Added current and longest consecutive UTC Daily streak, clickable UTC calendar date details, daily best time by difficulty across all completed Daily replays, and explicit 00:00 UTC reset/replay messaging. The bonus idempotency row is kept separate from best-time aggregation.

### Statistics and history

- Statistics now shows all-time completed results and time records alongside v4-only attempts, victories, win rate, failed/abandoned totals, mode/difficulty attempt breakdown, tracked mistakes/hints, completed-game averages and a 35-UTC-day activity bar chart.
- UI explains that win rate excludes legacy rows because the old schema did not record a reliable attempt denominator. Missing records are shown as unavailable/empty.
- History supports difficulty and mode filters and newest/oldest sorting, with stable session keys and existing loading/error/empty behavior.

### Training and hint presentation

- Added five interactive guided lessons: Sudoku rules, notes/candidates, Naked Single, Hidden Single and Naked Pair.
- Each lesson validates its board and applicable candidate/deduction through the engine. The Naked Pair exercise identifies the two pair cells, affected cell and eliminated digit. Checkpoints are monotonic and are considered advanced only after Room confirms the write.
- Game hint presentation now carries all cells involved in a logical hint; Naked Pair highlights both pair cells and the elimination target, while its explanation remains non-mutating.

## Persistence and migration

Room schema version is 4. Exported schemas 1–4 are retained under `app/schemas/dev.tien.sudoku.data.room/SudokuDatabase/`.

New tables:

- `game_attempt(sessionId PK)`: start, terminal status, mode/difficulty, time/counters and optional Daily date.
- `player_profile(profileId PK)`: one local XP total, initialized to zero.
- `achievement_progress(achievementId PK)`: capped progress and first unlock timestamp.
- `daily_completion(utcDate, difficulty PK)`: one daily completion/reward per date and difficulty; unique session ID.
- `tutorial_progress(tutorialId PK)`: monotonic checkpoint and completion state.

Migration 3→4 adds XP columns with zero defaults to existing history, creates progression tables/indexes, initializes a zero profile, and marks existing active games `IN_PROGRESS`. Existing active snapshots, undo/redo, mode configuration, history and DataStore settings are not discarded. Terminal legacy results intentionally remain outside the new attempt denominator and are not converted into achievements or rewards. No destructive migration fallback is configured.

Instrumentation source includes direct v3→v4 and full v1→v4 migration checks; it also asserts preservation of an active-game undo row. These scenarios compiled but have **not executed** on Android, so actual migration/SQLite behavior is not claimed as verified.

Attempt semantics: an installed, playable generated game is `IN_PROGRESS`; a win is `COMPLETED`; a mode failure is `FAILED_<reason>`; explicit replacement/discard is `ABANDONED`. Abandoned attempts are not wins or XP rewards. Terminal and reward writes are transactional and keyed by session ID.

## Feature-to-source mapping

| Feature | Source |
|---|---|
| XP, levels, UTC streaks, achievement definitions | `app/src/main/java/dev/tien/sudoku/data/progression/ProgressionRules.kt` |
| Repository contract and progression read model | `app/src/main/java/dev/tien/sudoku/data/progression/ProgressionRepository.kt` |
| Room entities, DAOs, transaction and migration | `app/src/main/java/dev/tien/sudoku/data/room/Entities.kt`, `Daos.kt`, `RoomGameRepository.kt`, `SudokuDatabase.kt` |
| Interactive tutorial and engine-derived examples | `app/src/main/java/dev/tien/sudoku/game/TrainingTutorial.kt`, `ui/screens/TrainingTutorialScreen.kt` |
| Profile, achievements and calendar | `app/src/main/java/dev/tien/sudoku/ui/screens/ProgressionScreen.kt` |
| History, charts and filtering/sorting | `app/src/main/java/dev/tien/sudoku/ui/screens/HistoryScreen.kt`, `StatisticsScreen.kt`, `ui/viewmodel/InsightsViewModels.kt` |
| Routes and one-shot notices | `app/src/main/java/dev/tien/sudoku/ui/Navigation.kt`, `ui/viewmodel/InsightsViewModels.kt` |
| Room migration/transaction instrumentation | `app/src/androidTest/java/dev/tien/sudoku/data/ModeMigrationTest.kt`, `RoomPersistenceIntegrationTest.kt` |
| Progression/tutorial/history tests | `app/src/test/java/dev/tien/sudoku/data/progression/`, `game/TrainingTutorialTest.kt`, `ui/viewmodel/InsightsViewModelsTest.kt` |

The feature-level status matrix is [`M11_FEATURE_MATRIX.md`](M11_FEATURE_MATRIX.md); XP, levels, achievements and attempt rules are specified in [`PROGRESSION_SPEC.md`](PROGRESSION_SPEC.md). The Room architecture and course map were updated in [`ARCHITECTURE.md`](ARCHITECTURE.md) and [`COURSE_TRACEABILITY.md`](COURSE_TRACEABILITY.md).

## Host-side verification

Commands ran sequentially with JDK `/home/tien/android-studio/jbr`, SDK `/home/tien/Android/Sdk`, `--no-daemon --max-workers=2`:

| Command | Exit | Result |
|---|---:|---|
| `./gradlew :sudoku-engine:test --no-daemon --max-workers=2` | 0 | 51 tests, 0 failed, 0 errors, 0 skipped. |
| `./gradlew :app:testDebugUnitTest --no-daemon --max-workers=2` | 0 | 59 tests, 0 failed, 0 errors, 0 skipped. |
| `./gradlew :app:assembleDebug --no-daemon --max-workers=2` | 0 | Genuine debug APK assembled. |
| `./gradlew :app:lintDebug --no-daemon --max-workers=2` | 0 | 0 errors, 5 warnings and 3 informational hints; warnings are dependency-version advice, no suppression added. |
| `./gradlew :app:assembleDebugAndroidTest --no-daemon --max-workers=2` | 0 | Instrumentation APK compiled; 13 `@Test` methods are present. **Compiled does not mean executed.** |

An earlier in-progress test run exposed an invalid Hidden Single fixture and a stale test fake; those were corrected, then the final app test suite above passed. `adb devices -l` could not start the ADB server in the sandbox because opening its local smart-socket listener was denied (`Operation not permitted`). No emulator was launched and no connected tests or actual screenshots were obtained.

## M11 candidate APK

- Path: `/home/tien/sudoku-android/app/build/outputs/apk/debug/app-debug.apk`
- Application ID: `dev.tien.sudoku`
- Version: `1` / `0.1.0`
- Size: `14,395,315` bytes
- SHA-256: `47374931b158ca0005efd39839f13d41821ba1451320d310333941b3d118de88`
- Signature: verified by Build Tools 36.0.0, Android debug signer, APK Signature Scheme v2 valid.
- Checksums: [`reports/m11/apk.sha256`](../reports/m11/apk.sha256); source/schema inventory: [`reports/m11/source-checksums.sha256`](../reports/m11/source-checksums.sha256).
- Screenshots: none; no real device/emulator rendering was available.

## Remaining risks and M12 proposal

- P0/P1 host defects found in the M11 flows: none known after final host regression. Runtime behavior remains unverified, so this is not a release-readiness claim.
- Execute connected Compose, Room, DataStore and migration tests on an authorized physical Android device; verify app launch, gameplay, Daily UTC boundary, transactional duplicate prevention, tutorial persistence, settings, accessibility, offline behavior and process-death restoration.
- Inspect actual screenshots at narrow/wide layouts and increased font scale; use TalkBack and verify daily calendar semantics and Naked Pair outlines.
- Review Logcat for crashes/ANRs and run the manual M06 QA checklist. Do not clear application data during verification.
- No further feature development is proposed. M12 should be a verification, defect-fix and delivery evidence pass only. The approved feature scope remains frozen.

## Tiếng Việt — trình bày ngắn

Room v4 thêm attempt ledger để tính tỷ lệ thắng chính xác từ phiên bản có theo dõi đầy đủ. Khi thắng, một transaction ghi lịch sử, cập nhật attempt, cộng XP, lưu bonus Daily, tính achievement rồi xoá game đang chạy. Khóa `sessionId` chống ghi kết quả và nhận thưởng hai lần. `ProgressionRules` định nghĩa điểm XP, ngưỡng level, streak UTC và điều kiện achievement. Compose nhận dữ liệu qua Flow → Repository → ViewModel StateFlow, rồi hiển thị hồ sơ, lịch Daily, biểu đồ và tutorial. Tutorial dùng các ví dụ được engine kiểm tra; Naked Pair đánh dấu cả cặp và ô bị loại ứng viên. Migration 3→4 chỉ thêm bảng/cột, không biến dữ liệu cũ thành attempt giả. Host build và unit tests đã chạy; migration, UI, accessibility và khôi phục sau process death vẫn cần xác minh trên thiết bị Android thật.
