# M08 — Game Modes & Mode-Aware Persistence

**State:** Implemented and host-verified; submitted for Director review. M06 remains partial because Android runtime evidence is still missing.

## Mode matrix

| Mode | Distinct behavior | End condition | Stored result / scoring |
|---|---|---|---|
| Classic | Existing relaxed Sudoku gameplay | Valid solved board | Completed result, standard score |
| Daily Challenge | Seed derives from generator version, ISO UTC date and difficulty; screen displays UTC reset | Valid solved board | Mode/date retained in active snapshot; +250 completion bonus |
| Time Attack | Select 3, 5 or 10 active minutes; pause/background stops elapsed time; board shows remaining time | Valid solve or active-time limit expires | Failed timeout is a result, score is zero; completion gets remaining-time bonus |
| Zen | Solution-mismatch entries do not increase the mistake counter; row/column/box rules and givens remain enforced/displayed | Valid solved board | Completed result, no mode bonus |
| Survival | Select 3, 5 or 10 solution-mismatch mistakes | Valid solve or configured mismatch count reached | Failure recorded once; failure score is zero; +100 completion bonus |
| Training | Guidance text changes with selection, clue/editable status, notes/value mode and cell contents | Valid solved board | Completed result; +50 completion bonus |

All modes reuse the existing solver, seeded generator, immutable `GameSession`, notes, undo, erase, hints, pause, and Room repository. Difficulty remains EASY/MEDIUM/HARD; no extra difficulty labels were added. Canceled generation creates no game session, install or history result.

## Mode rules and score

Daily seed is 64-bit FNV-1a over `sudoku-daily-v1:<ISO UTC date>:<difficulty>`, giving deterministic puzzles for the same date/difficulty and distinct seed inputs across dates. A saved daily session retains its original date across restore and midnight. The UI presents the next midnight reset in UTC.

Time Attack limits 3/5/10 minutes of active monotonic time. The game fails at the limit, including when pause or an input event observes expiration; process downtime is excluded because restored sessions start paused. Survival counts a changed value that disagrees with the verified solution; the run fails when the configured threshold is reached. Zen keeps mismatch feedback available but does not add mismatch strikes. All modes still require an engine-valid completed board and preserve givens.

Completed score: base EASY 1,000, MEDIUM 1,500, HARD 2,000; subtract 50 per mistake and 100 per hint; add Daily 250, Survival 100, Training 50, or 10 points per remaining Time Attack second. Classic and Zen add no bonus. Clamp to zero. Failed runs score zero. Room stores the final score so a future scoring-rule change cannot rewrite old results. The formula is an internal product rule, not a lecturer requirement.

## Room v2 migration

`SudokuDatabase.VERSION` is now 2 and `MIGRATION_1_2` is registered without destructive fallback. It adds `modeId` and nullable mode parameters to `active_game`, plus `modeId` and `score` to `game_history`. Existing active games/results default to `CLASSIC`; historical score defaults to zero, without synthetic backfill. Schema v1 is retained and schema v2 is exported. Completed-only SQL aggregates now provide counts, averages and best times by mode; ended Survival/Time Attack outcomes appear in History but do not count as wins/statistics.

An instrumentation migration scenario inserts v1 active/history rows, runs 1→2, and checks retained IDs/data and Classic defaults. It compiles as part of the Android test APK but has **not been executed** without a device. Migration behavior therefore remains runtime-unverified.

## Architecture / course mapping

`GameModeConfig` and `GameModeScoring` live in the app domain; the pure Kotlin/JVM engine remains unchanged and Android-free. `StartMode` is a ViewModel event. Existing cancellable background generation receives either a random seed or the deterministic Daily seed. The session stays the only live source of board/timer/counter state; Room is the durable snapshot/result source. Room terminal insertion remains idempotent by session ID, and result navigation waits for persistence. See [ARCHITECTURE.md](ARCHITECTURE.md) and [COURSE_TRACEABILITY.md](COURSE_TRACEABILITY.md).

Vietnamese defense note: `GameModeConfig` gom luật theo từng chế độ, nhưng toàn bộ vẫn dùng chung `GameSession` và Sudoku Engine. Daily Challenge tạo seed từ ngày UTC và độ khó nên cùng cấu hình sẽ cho cùng đề. Time Attack chỉ tính thời gian đang chơi; Survival dừng khi đạt giới hạn lỗi; Zen không cộng lỗi đáp án; Training thay đổi hướng dẫn theo thao tác. Room v2 lưu mode và điểm; migration giữ game cũ bằng cách gán Classic. Điểm được tính theo công thức minh bạch, không phải tiêu chuẩn của giảng viên.

## Verification evidence

| Command / check | Result |
|---|---|
| `./gradlew :app:compileDebugKotlin --no-daemon --max-workers=2` | BUILD SUCCESSFUL; 36 s. Host worker required execution outside its network namespace because Gradle could not find a usable interface inside the sandbox. |
| `./gradlew :sudoku-engine:test --no-daemon --max-workers=2` | BUILD SUCCESSFUL, task UP-TO-DATE. No engine source changed; established baseline is 48 tests. |
| `./gradlew :app:testDebugUnitTest --no-daemon --max-workers=2` | BUILD SUCCESSFUL; 42 tests, 0 failures/errors/skips. |
| `./gradlew :app:assembleDebug --no-daemon --max-workers=2` | BUILD SUCCESSFUL. |
| `./gradlew :app:lintDebug --no-daemon --max-workers=2` | BUILD SUCCESSFUL; 0 errors, 5 version-update warnings and 2 informational hints. |
| `./gradlew :app:assembleDebugAndroidTest --no-daemon --max-workers=2` | BUILD SUCCESSFUL; instrumentation APK compiles, not executed. |
| `adb devices -l` | No attached device. Sandboxed adb server could not bind; elevated device query returned an empty attached-device list. No emulator launched. |

App unit XML reports total 42 tests, 0 failures, 0 errors and 0 skipped. Ten Android instrumentation `@Test` methods are present and compiled; none were executed. The Sudoku engine task was UP-TO-DATE and no engine source was modified.

## Candidate APK and integrity

- APK: `app/build/outputs/apk/debug/app-debug.apk`
- Size: 13,777,265 bytes
- SHA-256: `73a415f34ff73d144d255e075239c838b1a01c351696c369cdf9523bd68142d5`
- Application ID/version: `dev.tien.sudoku`, versionCode `1`, versionName `0.1.0`; minSdk 26, targetSdk 37.
- Signature: `apksigner verify --verbose --print-certs` verified the APK using APK Signature Scheme v2. It is signed with the Android debug certificate (SHA-256 `9f9f02754fab6088d7a5ab7f7e10bc98d30ed5acb707f53cc10a65da0ee9696f`). This is a debug candidate, not a release-signed artifact.
- APK provenance: assembled from this isolated repository after the M08 source changes; its file timestamp follows the changed Room/session/mode source. This proves build provenance, not that the app launches.
- Checksum inventory: `reports/m08/source-checksums.sha256`; 110 entries cover source/tests, Gradle configuration and wrapper, Room schemas, documentation (excluding this self-referential report), and preserved M02/M03 experiment evidence. Manifest SHA-256: `55ead5c01e6ba17306808c783aa5d8ad2ce36255c4b600600beabcf81b8056c5`; all entries verified with `sha256sum -c`.

## Remaining limits

- Device installation, visuals, mode usability, Room migration execution, actual Room transaction behavior, process-death restoration, TalkBack and offline operation remain unverified. Preserve M06_PARTIAL.
- Daily generation succeeds only if the existing bounded engine can meet the requested algorithmic difficulty for that deterministic seed; generation failure is explicit and retrying the same date/difficulty uses the same seed.
- History stores ended mode results, but only completed games contribute to per-mode statistics. There is no leaderboard, win-rate denominator, cloud account or online service.
- M08 is not release acceptance. Proceed to M09 only after Director review.
