# M06 — Quality Assurance & Release Readiness Report

**Date:** 2026-12-14<br>
**Status:** M06_PARTIAL<br>
**Scope:** Host-side audit, bounded autosave hardening, regression/build checks. No Android device was available.

## 1. Executive summary

The isolated Android project built successfully and host-side regression checks pass: 48 Sudoku engine tests and 35 app JVM tests. Debug APK assembly, lint and instrumentation APK compilation succeeded. Review exposed and fixed a critical persistence ordering defect under queue saturation and a completion retry regression introduced during hardening. The persistence queue is now bounded to 32 queued requests, with same-session snapshot coalescing and an ordered critical-operation barrier.

No device was attached. M06 therefore remains **PARTIAL**: installation/launch, connected Compose/Room/DataStore tests, actual process-death restore, screenshots, visual/accessibility checks and offline runtime behavior are all NOT RUN. The app is not release-ready until these are completed.

## 2. Repository and artifact integrity

- Independent Git root: `/home/tien/sudoku-android`.
- HEAD: `51af70cb6b35aa86c5c2dbc1f171c906384c2f1a`.
- Worktree already contained uncommitted M04/M05 modifications and untracked M04/M05 source, tests and reports. Those changes were preserved; no commit, reset, push or parent-repository operation was performed.
- The M05 checksum inventory verified every historical entry except the two files intentionally changed for M06: `GameViewModel.kt` and `GameViewModelTest.kt`. M05 inventory remains unchanged as a historical record.
- M02 canonical generation CSV SHA-256 remains `788f733c3332ad7c4b56591940926bdd6396e7b286861e67ef73b0ec7ae163ef`; M03 holdout file `reports/m03/engine-holdout.csv` SHA-256 remains `3179a980c084b983ffecbb771d9e31c69b36dcc486c3f7ce59167ec52bad887d`.
- Gradle Wrapper remains pinned to Gradle 9.7.0 and its existing distribution checksum. Dependency pins were not changed.
- Updated source/config checksum inventory: `reports/m06/source-checksums.sha256` (69 entries); manifest SHA-256 `061cd951c862af5b6895f09e025e4c4e7bbb7089e9890e3e247d063c64e7aa3e`. All 69 entries verified with `sha256sum -c reports/m06/source-checksums.sha256`.
- The previous equal M02/M03 APK sizes remain an unexplained historical observation, not evidence of a defective artifact. The current APK was freshly assembled; DEX inspection found `GameViewModel`, `RoomGameRepository`, `HistoryScreen` and `StatisticsScreen` in the package. This confirms expected implementation classes are packaged, not that the app runs correctly.

## 3. Persistence audit and hardening

### Findings and changes

The previous `Channel` queue was unbounded. It is now a 32-entry `Channel` with a count maintained by the ViewModel actor. Queued Save requests for the same active session share a marker and mutable pending slot; updates coalesce to the latest complete `GameSession` snapshot, including board, notes, counters and undo state. The coalescing map cannot grow beyond the number of queued entries. One failed latest request and one pending critical operation are retained outside that queue, so those slots are also bounded.

Install, completion, abandon and invalid-save discard operations are never coalesced or silently dropped. Earlier requests in the queue drain in FIFO order before an overflowed critical operation. This prevents an older install from running after a newer replacement. Queue-pressure critical operations are attempted when earlier work drains. A genuine critical database failure remains pending and waits for explicit user retry. Completion result navigation remains gated on an acknowledged `Recorded`/`AlreadyRecorded` result.

### Persistence guarantees and limits

| Concern | Implemented behavior |
|---|---|
| Immediate queueing | Each meaningful gameplay mutation queues a full session snapshot; same-session queued Saves coalesce. Install/Complete/Abandon/Discard operations use ordered operation entries. |
| Durable acknowledgement | A Room repository `Saved`, `Recorded` or `AlreadyRecorded` response is received after its database operation/transaction returns. Queue submission alone is not durable acknowledgement. UI exposes saving/error state. |
| Queue bound | At most 32 queued entries, plus one in-flight operation, one bounded failed request and one critical pending slot. |
| Checkpoint | Timer snapshots are offered every 15 seconds; ordinary mutations, pause/background and lifecycle transitions queue immediately. |
| Maximum queue delay | No time-based upper bound. FIFO position is bounded, but storage latency can be arbitrarily long or fail. No absolute data-loss window is claimed. |
| Abrupt termination | Unacknowledged queued/in-flight mutations can be lost. Room transaction atomicity is implemented, but actual device interruption behavior was not run here. Timer progress since its most recent committed checkpoint may also be lost; a 15-second schedule is not a strict maximum under a slow/full queue. |
| Stale writes | Actor serialization and session-aware Save/Delete behavior reject stale session snapshots in repository logic; M06 adds FIFO critical barriers for full-queue operations. |
| Completion | Repository transaction inserts history idempotently by session ID and retires the active session atomically. Result navigation waits for persistence acknowledgement. |
| Failed completion | Completed game remains in memory and is visibly reported as unsaved; explicit retry is required. Device/database failure scenario remains unexecuted. |
| Replacement | Old game remains available while replacement generation runs. The new session install is ordered after prior queued work. If generation fails, prior in-memory session is restored. A queue-pressure critical install remains pending until it is written. |

### Regression tests added

Five GameViewModel tests exercise slow storage coalescing, completion ordering, visible failed-write/retry behavior, replacement install ordering and bounded-queue pressure/latest-session persistence. The first run exposed M06-001; after that fix, another run exposed M06-002; both were corrected, and the final full app suite passes.

## 4. Focused code-quality review

- **P0:** None found in host-side review.
- **P1 resolved:** M06-001 queue overflow could let a newer critical install run before older queued installs; fixed with FIFO drain/barrier and regression coverage.
- **P1 resolved:** M06-002 completion failure could retry automatically; fixed so completion remains pending until explicit retry.
- **P3 resolved:** Result-navigation deduplication previously retained all completed session IDs in a process-lifetime set; it now retains only one ID.
- **P2 open:** Actual Android execution and real Room/DataStore integration remain unverified due no device.
- **P2 limitation:** Queue capacity is bounded, but storage latency and resulting data-loss time window are not strictly bounded.
- **P3 historical:** Same byte size across M02/M03 APKs remains unexplained; current APK provenance checks pass as described above.

The Sudoku engine was not changed. Generator algorithms and difficulty thresholds are unchanged, so canonical M02 generation experiment was not rerun. Both existing experiment artifacts and checksums were preserved.

## 5. Host verification evidence

Environment activation used `JAVA_HOME=/home/tien/android-studio/jbr` and `ANDROID_HOME=/home/tien/Android/Sdk`. Android SDK Build Tools 36.0.0 and the project Wrapper were used. Commands ran sequentially with `--no-daemon --max-workers=2`.

| Command | Result | Evidence |
|---|---|---|
| `./gradlew :sudoku-engine:test --no-daemon --max-workers=2` | Exit 0; Gradle initially reported UP-TO-DATE. | Final XML reports 48 tests, 0 failures, 0 skipped. |
| `./gradlew :sudoku-engine:test --no-daemon --max-workers=2 --rerun-tasks` | Exit 0; actual task execution. | `:sudoku-engine:test` ran successfully; same 48-test XML, 0 failures/skips. |
| `./gradlew :app:testDebugUnitTest --no-daemon --max-workers=2` | Final exit 0. | 35 tests, 0 failures, 0 skipped. One intermediate run failed on completion retry and passed after correction. |
| `./gradlew :app:assembleDebug --no-daemon --max-workers=2` | Exit 0. | Fresh APK packaged from current source. |
| `./gradlew :app:lintDebug --no-daemon --max-workers=2` | Exit 0. | Zero lint errors. Five informational dependency-version notices: Gradle, AGP, Compose BOM, Kotlin JVM and Kotlin Compose plugin updates. Pins were preserved. |
| `./gradlew :app:assembleDebugAndroidTest --no-daemon --max-workers=2 --rerun-tasks` | Exit 0; 54 actionable tasks executed. | Fresh instrumentation APK compile/package. Eight scenarios (3 Compose, 4 Room, 1 DataStore) compiled, not executed. Instrumentation APK SHA-256: `03ae8ca8738e4830f3ee22504dc35d5118fd4d7dd9e81726cc21ceec4688c45d`. |
| `./gradlew :app:connectedDebugAndroidTest --no-daemon --max-workers=2` | **NOT RUN** | `adb devices -l` returned no device entries. |

The APK is `/home/tien/sudoku-android/app/build/outputs/apk/debug/app-debug.apk`, 13,750,106 bytes. Application ID `dev.tien.sudoku`, version code `1`, version name `0.1.0`, min SDK 26, target/compile SDK 37. `apksigner verify --verbose --print-certs` reported `Verifies`, one Android Debug signer, APK Signature Scheme v2 valid. SHA-256:

```text
f6f240d43bdd539f4097482619c69c7e899f0a44c7442f3017c3e5b0222f434d
```

The five lint notices are version update suggestions, not lint errors. No dependency version was upgraded. APK DEX includes the expected current gameplay, persistence and product-screen implementation classes.

## 6. Device/runtime status

ADB host-authorized check returned:

```text
List of devices attached

```

No physical device was available. The low-memory emulator was not launched. Consequently, APK install/launch, Room transactions, on-disk DataStore, actual process-death restore, navigation usability, timer lifecycle, offline operation, screenshots, TalkBack and performance/logcat checks are all **NOT RUN**. See `docs/QA_CHECKLIST.md` for the exact device runbook. A dedicated physical Android device/test profile is preferred; a separate Android host with sufficient memory for an emulator is an alternative.

## 7. Academic alignment and owner explanation

The project applies Kotlin classes/functions in the pure-JVM engine and session models; Compose renders immutable state and emits events; ViewModel/StateFlow and coroutines handle gameplay and asynchronous work; Navigation Compose provides destinations; Room/SQL and Repository support local persistence and statistics; DataStore persists preferences; semantic labels support accessibility. REST APIs, Retrofit and Coil are not used because the product is offline-first and has no established online feature. These are internal engineering choices, not lecturer-approved requirements. Course notes were summarized from the Project Director's independent review; original slide files were not personally inspected.

**Giải thích ngắn:** Hàng đợi lưu game có giới hạn 32 mục. Các snapshot Save cùng session được gộp thành trạng thái mới nhất; các thao tác quan trọng như thay session và hoàn thành vẫn giữ thứ tự và không bị bỏ. Khi queue đầy, worker xử lý hết thao tác cũ trước khi ghi thao tác quan trọng đang chờ. Nếu Room trả lỗi thật, ứng dụng giữ trạng thái lỗi và chờ người chơi bấm thử lại. Unit test đã tái hiện lỗi thứ tự và xác nhận bản sửa. Tuy vậy, chưa có thiết bị để kiểm chứng database, khôi phục sau process death hoặc giao diện chạy thực tế.

## 8. Remaining risks and owner action

M06 cannot be accepted fully until the device checklist is completed. The owner must provide/authorize a physical Android phone with USB debugging (preferred) or a separate capable Android test host. Use a dedicated test installation to avoid modifying personal Sudoku data. Do not clear application data without explicit approval. Then execute connected instrumentation and the manual scenarios, save genuine screenshots/logs, and verify restore/history/settings on the device.

Current release-readiness assessment: **NOT RELEASE-READY** pending M06 runtime and accessibility verification. No automatic M07 work was started.
