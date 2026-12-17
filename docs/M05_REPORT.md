# M05 Report — Complete Product & UX Integration

**Status:** M05_COMPLETE at implementation, build and automated-test level. This is not final product release acceptance. Real-device runtime, visual usability, TalkBack and storage execution remain open for M06.

## 1. Executive summary

The former Statistics placeholder is now backed by Room aggregates. M05 adds a filtered, chronological History list; a reactive statistics dashboard; persistent settings for theme and visual feedback; an offline rules/help screen; and Home/Result navigation to those destinations. Board settings affect display only, not Sudoku rules or completion. Room history represents completed gameplay only; no sample data is inserted.

The final engine suite passes 48 tests and the app JVM suite passes 30 tests (78 total). The debug APK builds, verifies with one APK signer, and contains the M05 History, Statistics, Help and Settings implementations. Lint exits successfully with zero errors and five dependency update warnings. Eight instrumentation scenarios compile, but connected execution is NOT RUN because no device is attached.

## 2. Repository and baseline

- Project root and independent Git root: `/home/tien/sudoku-android`.
- HEAD remains the M03 checkpoint: `51af70cb6b35aa86c5c2dbc1f171c906384c2f1a`.
- M04 and M05 source/document changes are local and uncommitted. No commit or push was created. The M04 worktree changes were preserved; parent repository `/home/tien` was not used or modified.
- Existing dependency matrix was preserved: Gradle 9.7.0, AGP 9.3.1, Kotlin/Compose Compiler 2.4.21, Compose BOM 2026.09.00, KSP 2.3.12, Room 2.8.5, Preferences DataStore 1.3.0, JDK 25 runtime, Java/Kotlin target 17, API 37, Build Tools 36.0.0, minSdk 26 / targetSdk 37. No dependency was added for M05.
- The M04 checksum inventory was checked before M05 source edits. The M02 canonical experiment remains SHA-256 `788f733c3332ad7c4b56591940926bdd6396e7b286861e67ef73b0ec7ae163ef`; M03 holdout remains `3179a980c084b983ffecbb771d9e31c69b36dcc486c3f7ce59167ec52bad887d`.

### APK provenance

M02/M03 reported APKs with the same byte size but different hashes. M04 later forced an assembly from then-current source and overwrote the earlier output; the original discrepancy remains an unresolved historical observation and is not evidence of a defect.

The M05 APK was freshly assembled from the current source. Its package metadata identifies `dev.tien.sudoku`, version `0.1.0`, minSdk 26, target/compile SDK 37. It has 16 DEX files. DEX inspection found `HistoryScreenKt`, `StatisticsScreenKt`, `HelpScreenKt`, `SettingsScreenKt`, `HistoryViewModel` and `StatisticsViewModel`. The signed APK verifies with one signer using APK Signature Scheme v2. This establishes artifact provenance and packaging only, not runtime behavior.

## 3. M04 persistence review

1. **Immediate persistence:** generated game install and accepted session mutations enqueue a full snapshot. This includes board values, notes, undo history, hint/mistake counters, selection/input mode, pause and background transitions. Timer snapshots enqueue every 15 seconds; the one-second display tick does not write Room.
2. **Durable commit point:** a successful Room transaction is the committed snapshot. Live UI state changes before the write finishes; a completed write is not a synchronous fsync acknowledgement.
3. **Abrupt termination:** the in-flight Room transaction may commit or roll back atomically; queued coroutine requests can be cancelled/lost. Recovery returns the last committed snapshot. Timer loss is up to one 15-second checkpoint interval plus any pending database work. Zero-loss is not claimed.
4. **Queue latency:** the ViewModel uses an unbounded FIFO channel. It serializes accepted requests, but has no capacity limit and no maximum wait-time guarantee. This remains a backlog risk if storage stalls.
5. **Stale snapshots:** Room updates only an existing active row with the same session ID, preventing another/replaced session from recreating it. A row revision is incremented but not compared with an incoming revision; same-session ordering relies on the single production ViewModel FIFO. Multiple writers/processes would need optimistic revision checks.
6. **Completion failure:** result insertion and active-row retirement share one transaction and the session ID is unique. On failure both DB operations roll back; the live session remains completed, navigation waits, and the UI offers retry. Repeated completion is idempotent.
7. **Replacement:** an unfinished game requires confirmation. Failed/cancelled generation restores the previous paused session. Installing a generated replacement deletes/inserts in one transaction; failure preserves the previously committed row. The new in-memory session is not durable until its install/retry succeeds.
8. **Restore/recovery:** initial restore is gated before new-game start. Valid snapshots restore paused with puzzle, notes, counters, timer and undo. Corrupt or unsupported snapshots remain stored until explicit discard; database read failure offers retry and does not silently generate a substitute.

These are source-level and JVM-reviewed guarantees. Room transaction, process-kill and file-restoration runtime behavior has not been executed in this session.

## 4. Implemented screens and behavior

| Screen | M05 behavior |
|---|---|
| Home | New Game, Continue, Statistics, History, Settings and Help. Shows actual active session difficulty, filled count and elapsed time. Existing confirmation protects unfinished progress. |
| Difficulty | Easy/Medium/Hard with engine-profile descriptions; selecting a level generates the actual puzzle. |
| Game | Existing board and controls now consume persistent highlight/error preferences. Navigation remains single-top for repeated actions. |
| Result | Completion summary with direct History and Statistics links. No false “not saved” text remains; the result route is reached only after completion persistence succeeds or is already recorded. |
| History | Room-backed newest-first LazyColumn, stable session keys, difficulty chips, date, active time, mistakes, hints, completed status, loading/empty/error/retry states. Read-only; no destructive delete action. |
| Statistics | Actual persisted completed-game count, counts by difficulty, per-level best/average time, total active time and average mistakes/hints; empty and missing category values handled. |
| Settings | System/Light/Dark, error feedback, related-cell highlight and matching-number highlight. Values persist through DataStore and affect actual theme/board rendering. Help and About actions are available. |
| Help | Offline, scrollable beginner rules and explanations of givens, values, notes, undo, erase, hints, pause and mistake counting. |

The app retains its existing restrained evergreen/mint/gold Material 3 palette and original vector launcher icon. Screens use consistent typography, cards, vertical scrolling and support dark theme. No screenshot was obtained; actual visual quality is not verified.

## 5. History, statistics and settings semantics

- Only completed games are in `game_history`; abandoned games do not count as wins. The primary key is session ID. Duplicate completion does not create another record.
- SQL ordering is completion timestamp descending, then session ID descending as a stable tie-breaker. Filtering by difficulty is performed in the DAO query.
- Global and per-difficulty statistics are derived from actual completed rows using count/sum/average/minimum. Empty histories show an empty state. Missing difficulty groups show zero games and unavailable best/average times rather than invented values. No win-rate is calculated because the database does not record an eligible-game denominator.
- Average mistakes/hints include completed games only. “Total active time” is the sum of the stored active durations.
- Error feedback highlights both rule conflicts and values that differ from the known unique solution. Disabling feedback hides those visual marks only; validation, mistake accounting and win detection do not change. The two highlight settings control selected row/column/region and repeated digits respectively.
- Preference defaults are System theme, error feedback on, related highlight on and matching-number highlight on. Invalid/missing values fall back to defaults. Read failures surface a warning with defaults; write failures surface an error. Automatic note-cleanup setting is omitted because that behavior is not implemented.

## 6. Files changed or created for M05

- Data/query integration: `app/src/main/java/dev/tien/sudoku/data/GameRepository.kt`, Room DAO/entities/repository under `app/src/main/java/dev/tien/sudoku/data/room/`, and `data/settings/SettingsRepository.kt`.
- New presentation: `HistoryScreen.kt`, `StatisticsScreen.kt`, `HelpScreen.kt`, expanded `SettingsScreen.kt`, and `InsightsViewModels.kt`.
- Integration: `Navigation.kt`, `SudokuApplication.kt`, `HomeScreen.kt`, `GameScreen.kt`, `GameResultScreen.kt`, and `DifficultyScreen.kt`.
- Tests: `InsightsViewModelsTest.kt`, expanded `RoomPersistenceIntegrationTest.kt`, `DataStorePersistenceIntegrationTest.kt` and `BasicNavigationTest.kt`.
- Documentation: `README.md`, `docs/ARCHITECTURE.md`, `docs/COURSE_TRACEABILITY.md`, `docs/TEST_STRATEGY.md`, this report and `reports/m05/source-checksums.sha256`.

Some listed data/persistence files were first introduced as uncommitted M04 work and received M05 query/settings extensions. Existing M04 work was not reset or overwritten. The checksum inventory includes source, tests, project docs/build configuration and preserved experiment inputs; the report excludes itself to avoid a self-referential checksum.

The M05 inventory contains 82 entries and `sha256sum -c` exited 0 for all 82. Inventory SHA-256: `06fc887bedf03c643865ed01fe5c0ace331eb1ce2b2f718c562419a1ab52c08a`.

## 7. Automated tests and build evidence

Commands ran sequentially from `/home/tien/sudoku-android` with the Android Studio JBR, SDK and `--no-daemon --max-workers=2`. The default worker sandbox initially failed to create Gradle's local lock service (“Could not determine a usable wildcard IP”). Authorized host execution of the same project tasks succeeded without system configuration changes.

| Command | Exit | Result | Approx. Gradle duration |
|---|---:|---|---:|
| `./gradlew :sudoku-engine:test --rerun-tasks --no-daemon --max-workers=2` | 0 | 48 passed; 0 failures/errors/skips | 19 s |
| `./gradlew :app:testDebugUnitTest --rerun-tasks --no-daemon --max-workers=2` | 0 | 30 passed; 0 failures/errors/skips | 37 s |
| `./gradlew :app:assembleDebug --no-daemon --max-workers=2` | 0 | Fresh debug APK assembled | 13 s |
| `./gradlew :app:lintDebug --no-daemon --max-workers=2` | 0 | 0 errors; 5 dependency-version warnings | 41 s |
| `./gradlew :app:assembleDebugAndroidTest --rerun-tasks --no-daemon --max-workers=2` | 0 | 8 instrumentation scenarios compile | 41 s |

The 8 scenarios are 3 Compose navigation/game flows, 4 Room integration scenarios and 1 DataStore persistence scenario. Instrumentation was compiled, **NOT RUN**. No test was skipped in the JVM suites. Lint's five warnings recommend Gradle 9.9.3, AGP 9.5.3, Compose BOM 2026.12.00 and Kotlin 2.5.0; the frozen compatible versions were retained.

## 8. APK and device status

- APK: `app/build/outputs/apk/debug/app-debug.apk`
- Size: 13,750,106 bytes
- SHA-256: `16f1a9882ee962e2f02509afe2112f4c303f59a041353b91fcdd5efea9fa5582`
- Signature: verified; one signer; APK v2 signature true.
- Application ID/version: `dev.tien.sudoku` / `0.1.0`.
- Instrumentation APK: `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk`; size 1,276,320 bytes; SHA-256 `03ae8ca8738e4830f3ee22504dc35d5118fd4d7dd9e81726cc21ceec4688c45d`; assembly exit 0.
- Screenshot: none.
- `adb devices -l` with host permission: no devices attached. Emulator was not launched. App launch, actual UI, Room/DataStore runtime, TalkBack and offline device behavior are **NOT RUN / NOT VERIFIED**.

## 9. M06 device acceptance checklist

Record device/API, APK checksum, steps, logs and result for every check:

1. Install on a clean test profile and launch. Do not erase personal app data to simulate a fresh install.
2. Start Easy, Medium and Hard and verify loading/retry and requested level.
3. Enter and erase values; attempt to edit givens; exercise Notes, Undo and Hint; verify mistake policy and solve a puzzle.
4. Pause/resume, system Back, Home/Continue, rotation and background/foreground. Confirm active timer stops in pause/background.
5. Wait for the save indicator to clear, force-stop, relaunch and verify the same puzzle, values, notes, undo, counters and elapsed checkpoint return paused. Separately force-stop immediately after a move to observe pending-write loss.
6. Complete once; verify one Room history record, ordering, filters, date/duration/counters and matching statistics. Reopen/visit Result repeatedly to check duplicate prevention.
7. Change System/Light/Dark, error feedback and both highlights; force-stop/relaunch and verify persistence and behavior. Confirm disabling feedback does not affect validation/completion.
8. Run real Room and DataStore instrumentation tests plus connected Compose tests.
9. Check narrow portrait, landscape, wide display, increased system font and TalkBack semantics/touch targets.
10. Test offline/airplane mode. Inspect crashes/ANRs and logs.

Authorized-device ADB commands from the project root:

```bash
adb devices -l
sha256sum app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell monkey -p dev.tien.sudoku 1
adb shell am force-stop dev.tien.sudoku
adb shell monkey -p dev.tien.sudoku 1
adb logcat -d -s AndroidRuntime:E ActivityManager:I
adb shell dumpsys activity exit-info dev.tien.sudoku
./gradlew :app:connectedDebugAndroidTest --no-daemon --max-workers=2
```

`am force-stop` terminates the process but preserves app-private data. Do **not** run `adb shell pm clear dev.tien.sudoku` or uninstall an existing app to simulate process death; those erase saved progress/settings. A fresh-install check should use a separate test device/profile without existing project data.

## 10. Limitations and handoff

- M01/M03/M04 runtime obligations and M05 visual/usability checks remain for M06.
- The persistence queue is still unbounded; a stalled writer has no maximum wait-time guarantee.
- Actual Room SQL result ordering/aggregates, Room completion transactions and DataStore file reopen are covered by compiled instrumentation fixtures but not observed in a running Android process.
- Sudoku difficulty remains an engine proxy, not human-calibrated.
- No Git checkpoint was created in M05 because no commit authorization was given. No remote publish occurred.
- No source-engine algorithm or difficulty threshold changed. Canonical M02 and M03 holdout CSVs were preserved; no generation re-tuning/experiment was needed.

**Proposed handoff:** M06 should first run the included real-device checklist and address any runtime, accessibility or storage defects. This M05 turn does not begin M06.

## Tiếng Việt — Tóm tắt bảo vệ

Màn hình Lịch sử lấy các ván đã hoàn thành trực tiếp từ Room; màn hình Thống kê dùng các phép SQL `COUNT`, `SUM`, `AVG`, `MIN` nên không tự tạo số liệu. Mỗi kết quả dùng session ID làm khoá duy nhất; transaction hoàn thành thêm lịch sử và xoá ván hiện tại cùng lúc. DataStore lưu chế độ giao diện và ba lựa chọn hiển thị. Tuỳ chọn tắt lỗi chỉ ẩn dấu hiệu trên bàn, không thay đổi luật Sudoku hoặc điều kiện thắng. History ViewModel và Statistics ViewModel thu thập Flow rồi phát trạng thái bất biến cho Compose. Các test JVM đã chạy; test Room, DataStore, Compose mới được biên dịch, chưa chạy trên thiết bị. Vì vậy chưa thể kết luận giao diện hoặc phục hồi sau khi tắt tiến trình đã hoạt động đúng ngoài đời thực.
