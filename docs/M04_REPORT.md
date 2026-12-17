# M04 Report — Architecture, Room and Data Persistence

**Milestone status:** M04_COMPLETE at implementation, build and automated-test level. This does not claim on-device runtime or real-storage test execution.

## 1. Executive summary

M04 adds a Room-backed active-game snapshot, undo snapshots, completed-game history and SQL aggregates. A Preferences DataStore stores the System/Light/Dark theme choice. The existing GameViewModel remains the only live gameplay state owner; its serialized persistence queue writes immutable snapshots to Room and restores valid sessions paused.

The Android and Kotlin/JVM modules build with the pinned toolchain. The full Sudoku engine suite passes 48/48 tests and app JVM suite passes 27/27. Debug and instrumentation APKs assemble. Lint reports zero errors and five non-blocking version suggestions.

The four Room and one DataStore real-storage integration scenarios are implemented and compile into the instrumentation APK, but were NOT RUN. ADB found no attached device, and no emulator was started. Therefore Room transaction behavior, DataStore file reopen, process-death recovery, and runtime UI behavior remain unverified in this environment. M01 and M03 device/runtime obligations remain for M06.

## 2. Repository and baseline

- Independent Git root: /home/tien/sudoku-android.
- HEAD remains the accepted M03 checkpoint: 51af70cb6b35aa86c5c2dbc1f171c906384c2f1a.
- The tree was clean before M04 work. M04 source/document changes are currently local and uncommitted.
- The parent repository at /home/tien was not used as the project root or modified. No push or publication occurred.
- The accepted M02 canonical generation CSV remains SHA-256 788f733c3332ad7c4b56591940926bdd6396e7b286861e67ef73b0ec7ae163ef.
- The M03 holdout CSV remains SHA-256 3179a980c084b983ffecbb771d9e31c69b36dcc486c3f7ce59167ec52bad887d.
- No Sudoku engine algorithm, generation policy or difficulty threshold changed; no new generation experiment was required.

### APK provenance check

The M03 report recorded app-debug.apk at 12,518,543 bytes with SHA-256 15be03173a18be038b8f6418723f6804e1f892f07a572d58697687010fa8573e. The M02 report recorded the same byte size with a different checksum. This matching size alone was not proof of reuse or a defect.

Before M04 changes, a forced M03-source assembly produced 12,240,380 bytes with SHA-256 b1a291c6a5e3f4f0be6c2efad93898ac6476f4b2a7559bfb36fce14a8ee16e94. That prior APK was overwritten during the provenance check, so the original size discrepancy cannot now be investigated further.

The current M04 Gradle assembly produced a different 13,575,508-byte APK with SHA-256 d3336db388bff770b5ce0fc1dc11a5a15b85d7ba4e2a5f79d63414470f41e012. APK metadata identifies dev.tien.sudoku, version 0.1.0, minSdk 26 and targetSdk 37. The package has 16 DEX files, and DEX inspection found RoomGameRepository, generated ActiveGameDao_Impl and SudokuDatabase_Impl, GameEntityMapper and DataStoreSettingsRepository. The permissions dump showed only the AndroidX dynamic receiver permission; INTERNET permission is absent. This confirms packaging of the current persistence implementation, not successful launch or runtime operation.

## 3. Environment and version matrix

The command-line build used the installed host environment:

| Component | Verified value |
|---|---|
| OS | Debian GNU/Linux 13, x86_64 |
| Android Studio JBR | /home/tien/android-studio/jbr |
| Java runtime | OpenJDK 25.0.4.1 |
| Gradle Wrapper | 9.7.0 |
| Android Gradle Plugin | 9.3.1 |
| Kotlin and Compose Compiler plugin | 2.4.21 |
| KSP | 2.3.12 |
| Compose BOM | 2026.09.00 |
| Room | 2.8.5 |
| Preferences DataStore | 1.3.0 |
| Android SDK platform | API 37.0 |
| Android Build Tools | 36.0.0 |
| Java/Kotlin bytecode target | 17 |
| minSdk / targetSdk | 26 / 37 |

Room 2.8.5 and DataStore 1.3.0 were already pinned in the version catalog and are now used as app dependencies. KSP 2.3.12 was added for Room's Kotlin code generation. The actual compile, unit-test, APK and lint tasks verified compatibility of this matrix. No major toolchain upgrade was made. The memory-conscious Gradle settings remain a 1536 MiB heap, two maximum workers and parallel execution disabled.

## 4. Implemented persistence

### Room schema

Database: sudoku_local.db. Room version: 1. Exported schema: app/schemas/dev.tien.sudoku.data.room.SudokuDatabase/1.json.

| Entity | Role |
|---|---|
| ActiveGameEntity | One current unfinished puzzle: stable session ID, puzzle identity, difficulty/seed, givens, solution, current board, notes, selected cell, input mode, elapsed active time, counters, paused storage status, timestamps, snapshot schema version and revision. |
| ActiveGameUndoEntity | Up to 100 prior board/note/selection/input-mode states; composite key of session ID and step index; foreign key to the active session with ON DELETE CASCADE. |
| GameHistoryEntity | Compact completed result only, keyed by session ID to prevent duplicates; stores difficulty, puzzle identity, elapsed time, mistakes, hints and completion timestamp. |

The original puzzle and solution are stored as 81 digits each. Player values use another 81-digit string; zero is empty. Notes use 81 fixed-width, three-digit hexadecimal masks. Selected cells are flat indexes 0–80. Undo history is separated into child rows so it does not duplicate puzzle metadata. The current engine requires the requested level to match its assessed difficulty, so one named difficulty field represents both under that invariant.

History DAO queries expose Flow and compute completed count, average/best elapsed time, total mistakes/hints, and games by difficulty. The M05 history/statistics screens are not implemented yet.

### Repository and mapping

GameRepository defines the app-facing persistence boundary. RoomGameRepository implements active load/install/update/delete, completion, history observation and statistics observation. Room entities remain out of Composables. Explicit mappers validate compact encoding, enum values, snapshot version, timestamps, counters, notes, undo ordering, givens and puzzle identity.

Restore reads the active row and undo rows together in a Room transaction. Puzzle verification runs on Dispatchers.Default, not on the main thread. A valid snapshot becomes a paused GameSession. Unknown snapshot versions and corrupt values return InvalidSnapshot and remain stored until the user explicitly discards them. A database read failure similarly prevents a new game from silently replacing the old one.

Room database version 1 is exported and checked in. No destructive migration fallback exists. Future schema changes require an explicit, tested Room migration and a new exported schema.

### Autosave and state consistency

The GameSession in GameViewModel remains the sole live gameplay source. Room is the durable committed snapshot, not a second live state. The ViewModel sends accepted writes through one FIFO coroutine actor. Each game install, mutation, note/undo/hint/mistake update and explicit pause/background transition is queued as a complete snapshot. Session IDs prevent a write from an old session from updating a new one; the active row revision increments on successful saves.

Timer display uses the existing monotonic time source. While playing, persistence checkpoints elapsed time every 15 seconds rather than writing on each UI timer refresh. Pause/background saves immediately. Restored elapsed time starts from its stored value and the session remains paused; time spent outside the process is excluded.

The live board changes before Room completes the write. UI shows pending/saved errors and offers retry. Board mutations are enqueued immediately, but this is not a synchronous fsync acknowledgement. An abrupt process/device termination can lose an in-flight queued write and up to the 15-second timer checkpoint interval. No zero-loss guarantee is claimed.

### Completion and abandonment

Completion is recorded in one Room transaction: INSERT IGNORE the result keyed by stable session ID, then delete the matching active session. A repeated event returns AlreadyRecorded and cannot create a second history row. A stale active save uses an update that requires an existing active row with the same session ID, so it cannot recreate a completed row. The ViewModel navigates to Result only after Recorded or AlreadyRecorded; persistence failure remains visible and retryable.

Abandonment and restart do not create victory records. Abandonment deletes the current snapshot. A replacement is confirmed in Home; session writes and the next install are serialized, and installation replaces the active record atomically.

### Preferences DataStore

The application-scoped Preferences DataStore stores ThemeMode values SYSTEM, LIGHT and DARK, defaulting to SYSTEM. The settings screen writes the preference; the app collects the flow and applies the selected Material 3 color scheme reactively. Unknown stored strings use the safe default. Read IO errors map to defaults; failed writes return a typed error shown in Settings. Other preference controls are not offered until their behavior exists.

## 5. Tests and actual execution

All commands ran from /home/tien/sudoku-android with the host JBR, Android SDK, --no-daemon and --max-workers=2. Commands ran sequentially.

| Command | Exit | Executed result | Gradle duration |
|---|---:|---|---:|
| ./gradlew --version | 0 | Gradle 9.7.0; Launcher JVM 25.0.4.1 | 1 s |
| ./gradlew :sudoku-engine:test --rerun-tasks --no-daemon --max-workers=2 | 0 | 48 passed, 0 failed, 0 skipped | 23 s |
| ./gradlew :app:testDebugUnitTest --no-daemon --max-workers=2 | 0 | 27 passed, 0 failed, 0 skipped | 27 s |
| ./gradlew :app:assembleDebug --no-daemon --max-workers=2 | 0 | Genuine debug APK assembled | 14 s |
| ./gradlew :app:lintDebug --no-daemon --max-workers=2 | 0 | 0 errors, 5 warnings | 1m 7s |
| ./gradlew :app:assembleDebugAndroidTest --no-daemon --max-workers=2 | 0 | Instrumentation APK assembled; 8 test scenarios compile | 14 s |

App JVM XML results report 2 mapper tests, 11 GameSession tests and 14 GameViewModel tests; all have zero failures, errors or skips. Engine XML reports 48 tests across seven test classes. During development, a new test initially sent StartNewGame before completing initial repository restore; the test was corrected to wait for the restore gate. Test cases that started an active timer now pause before virtual scheduler cleanup. The final full app suite passed, including two replacement-session recovery cases.

Four Room scenarios and one real-file DataStore scenario are present in AndroidTest source and compile successfully. They were NOT RUN. The existing three Compose scenarios also compile and were NOT RUN. adb devices -l exited 0 and listed no devices. No emulator was launched. A default sandbox ADB-daemon startup first returned an operation-not-permitted socket error; the authorized device-list check completed and confirmed the device list is empty.

Lint report: app/build/reports/lint-results-debug.txt. Its five warnings recommend newer Gradle, AGP, Kotlin plugins and Compose BOM versions; the frozen versions remain build-compatible. APK packaging also reports libandroidx.graphics.path.so and libdatastore_shared_counter.so could not be stripped and were packaged unstripped; this is non-fatal.

## 6. APK evidence

- App APK: app/build/outputs/apk/debug/app-debug.apk
- Size: 13,575,508 bytes
- SHA-256: d3336db388bff770b5ce0fc1dc11a5a15b85d7ba4e2a5f79d63414470f41e012
- Package metadata: dev.tien.sudoku; version 0.1.0; minSdk 26; targetSdk 37; compile SDK 37.
- Instrumentation APK: app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
- Instrumentation APK size: 1,274,164 bytes
- Instrumentation APK SHA-256: f4b41c311493ce8b588422ff73d5ca82a1ab9af5da3472867efa7c4484683989
- Screenshot: none. No runtime was executed.

## 7. Files created or changed

- Gradle configuration: build.gradle.kts, app/build.gradle.kts, gradle/libs.versions.toml.
- Room schema: app/schemas/dev.tien.sudoku.data.room.SudokuDatabase/1.json.
- New persistence source: app/src/main/java/dev/tien/sudoku/data/GameRepository.kt; Room entities, DAOs, database, mappers and repository under app/src/main/java/dev/tien/sudoku/data/room; Preferences DataStore repository under app/src/main/java/dev/tien/sudoku/data/settings.
- Integration: app/src/main/java/dev/tien/sudoku/SudokuApplication.kt, MainActivity.kt, GameSession.kt, GameSessionSnapshot.kt, GameViewModel.kt, Navigation.kt, HomeScreen.kt, GameScreen.kt, Theme.kt and SettingsScreen.kt.
- Tests: GameSessionTest.kt, GameViewModelTest.kt, GameEntityMapperTest.kt, RoomPersistenceIntegrationTest.kt, DataStorePersistenceIntegrationTest.kt and updated BasicNavigationTest.kt.
- Documentation: README.md, docs/ARCHITECTURE.md, docs/COURSE_TRACEABILITY.md, docs/TEST_STRATEGY.md and this report.
- Source checksum inventory: reports/m04/source-checksums.sha256 (83 entries; SHA-256 2956938608ffc056e4fe509570600bcf5cf0cb6ce43efc70e25b2120299c4775). It covers project source, tests, schema, build files, README, course/architecture/test documents and preserved M02/M03 evidence; the M04 report itself is excluded to avoid a self-referential checksum; sha256sum -c verified all 83 entries.

## 8. Remaining risks and M06 obligations

- Room transaction and DAO behavior has not been executed on a device. Instrumentation compilation is not transaction proof.
- DataStore disk reopen and theme survival across app process recreation have not been run.
- Process kill/relaunch recovery is implemented in source but was not exercised. Any pending write remains inside the documented loss window.
- Runtime app launch, visual appearance, navigation on device, TalkBack behavior, adaptive sizes and connected gameplay tests remain unverified.
- M01 runtime and M03 runtime/visual/accessibility obligations remain mandatory for M06.
- Difficulty classes remain the engine's deterministic profile, not a human study.
- M04 edits have no Git commit. HEAD remains the accepted M03 checkpoint. No GitHub or other publishing action occurred.

## 9. Proposed M05 integration

Build history and statistics screens from GameRepository Flow and SQL aggregates; show empty states until real completed games exist. Expand Settings only for preferences with implemented behavior. Add user-facing recovery/error polish based on M06 device results. Do not add cloud, account, network leaderboard or sample statistics.

## Tiếng Việt — Tóm tắt để bảo vệ

Room lưu ván đang chơi và các bước undo; bảng lịch sử chỉ nhận kết quả đã hoàn thành. DAO thực hiện câu SQL và Flow phát thay đổi dữ liệu. Repository giúp ViewModel không phụ thuộc trực tiếp vào Room. Khi thắng, ứng dụng thêm kết quả và xóa bản ván hiện tại trong cùng transaction; session ID duy nhất chống ghi lặp. Trạng thái chơi được lưu qua một hàng đợi để tránh ảnh chụp cũ ghi đè thao tác mới trong cùng ViewModel. Khi khôi phục, app kiểm tra puzzle và ghi chú trên luồng nền, sau đó mở ván ở trạng thái tạm dừng. DataStore lưu giao diện sáng/tối/tự động. Việc lưu không thể bảo đảm tuyệt đối nếu tiến trình bị dừng đúng lúc một thao tác đang chờ ghi, nên ứng dụng hiển thị trạng thái và lỗi lưu. Các test Room/DataStore đã biên dịch nhưng chưa được chạy do không có thiết bị Android kết nối.
