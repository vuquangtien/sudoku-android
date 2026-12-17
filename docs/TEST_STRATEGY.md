# Sudoku Puzzle Game — Test Strategy (M09)

## M08 regression baseline

App JVM mode coverage includes deterministic Daily seeds, mode-config snapshot restore, time expiry, Survival mistake-limit failure, Zen strike behavior, score calculation, mode generation configuration and exactly-once terminal result handling. M09 adds new regressions below. Final totals are in `M09_REPORT.md`.

Room instrumentation includes Daily mode restore, terminal transaction idempotency, snapshot restoration, v1→v3 chain and direct v2→v3 migration. `:app:assembleDebugAndroidTest` compiles these scenarios; execution is NOT RUN because no authorized device is attached. Schemas v1, v2 and v3 are retained.

## Test layers and evidence boundary

| Layer | Verifies | M09 evidence |
|---|---|---|
| Pure Kotlin/JVM Sudoku Engine | Board rules, solver, generator, difficulty proxy, candidates and logical deductions | Final run and count are reported in M09_REPORT. |
| App JVM unit tests | GameSession, mapper, GameViewModel and History/Statistics ViewModel state with fake repositories/flows | Final run and count are reported in M09_REPORT; includes redo, branching and counters. Fake storage does not prove Room transactions or DataStore disk writes. |
| Android instrumentation: Room | Actual Room database/DAO, completion transaction/idempotency, filtered chronology, aggregates, snapshot/undo/redo recovery and migrations | Scenarios compile; connected execution NOT RUN. |
| Android instrumentation: DataStore | Real Preferences DataStore defaults, writes, file reopen and invalid-value fallback | Candidate and note-cleanup preferences included; scenario compiles, connected execution NOT RUN. |
| Compose instrumentation | Navigation/gameplay, Home/Continue, Result links, History/Statistics, Settings and Help | Three scenarios compile; connected execution NOT RUN. |
| Manual/device acceptance | Process kill/reopen, UI appearance, settings application, adaptive sizes, TalkBack, offline behavior, crash/ANR review | NOT RUN; ADB returned no device. See `QA_CHECKLIST.md`. |

The fake repository tests check ViewModel decisions only. Instrumentation tests exercise Android storage implementations but must be run on a device/emulator to establish runtime behavior. APK assembly is not proof of launch or usability.

## M09 regression focus

- `GameSessionTest`: redo after undo; clear redo on a new branch; restore notes/board; preserve historical mistakes and hints; exact Time Attack and Survival terminal lock; automatic candidates; optional invalid-note cleanup and undo restoration; logical and solution-based hint policies.
- `GameEntityMapperTest`: serialize and restore redo history, with restored sessions paused until Resume.
- `SudokuGameplayTest`: logical hint placement agrees with the known solution; conflicted boards do not receive a logical claim.
- `GameViewModelTest`: Daily seed selection, Survival terminal recording once, completion persistence and feedback-effect coexistence.
- Room instrumentation: active redo round-trip plus migration chain v1→v2→v3 and direct v2→v3; legacy numeric zero remains marked as uncalculated.
- DataStore instrumentation: defaults, automatic candidate display preference, invalid-note cleanup preference, file reopen and invalid theme fallback.

These tests cover ordinary domain rules on the JVM. They do not establish screen appearance, TalkBack behavior, Room/SQLite migration execution, on-disk DataStore writes or Android lifecycle/process restoration until connected instrumentation is run.

## App JVM tests

The 35 app tests include GameSession, GameViewModel, entity-mapper, insights ViewModel and M06 persistence actor regression coverage. These include history/statistics state, given protection, notes, undo, hints, timer, pause, restoration and completion sequencing. M06 additionally exercises rapid mutation coalescing, bounded queue pressure, FIFO replacement ordering, and explicit retry after failed persistence. Mapper tests validate valid round trips and corrupt/unsupported snapshots.

Room SQL aggregates and filtered order are asserted in the Room instrumentation fixture. Tests include zero-result history after abandonment, one-game averages/best time, multiple difficulty grouping, total elapsed and chronological order. They are compiled but not executed here.

DataStore instrumentation now checks defaults, updates to all four implemented preferences, reopening the same temporary file, and invalid theme fallback while preserving other values. It is compiled but not executed here.

## M06 device acceptance checklist

Record device model/API, APK SHA-256, steps, results and log evidence for each item:

1. Install and launch on a clean test device/profile; check Home and theme. Do not erase existing personal app data to create a “fresh” install.
2. Start Easy, Medium and Hard; verify generation/loading/error/retry and that the displayed level matches the requested engine profile.
3. Enter/erase values, select clues, toggle notes, undo, hint and complete a game. Confirm given clues remain unchanged and mistake increments follow the documented policy.
4. Pause/resume, press system Back, navigate Home/Continue, rotate, background/foreground, and vary system font size. Verify timer stops while paused/backgrounded.
5. Wait for the save indicator to clear, then force-stop and relaunch. Confirm the same puzzle, values, notes, undo, counters and elapsed checkpoint restore paused. Separately force-stop immediately after an action to observe the documented pending-write loss boundary.
6. Complete a game and verify one history row, correct date/duration/mistakes/hints, correct History sorting/filter, and matching Statistics totals/averages. Repeated result navigation must not duplicate it.
7. Change System/Light/Dark, error feedback and both highlights. Verify visible behavior immediately and after force-stop/relaunch. Confirm correctness/completion remain unchanged when feedback is off.
8. Run actual Room and DataStore integration tests and connected Compose instrumentation. Inspect empty, error and recovery states.
9. Check narrow portrait, landscape and larger display; no horizontal overflow, clipped critical controls, or unusably small touch targets. Enable TalkBack and inspect cells/actions.
10. Test in airplane mode/offline. Inspect crashes/ANRs and logs after use.

### ADB procedure (preserves app data)

From `/home/tien/sudoku-android` with an authorized device attached:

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

`adb shell am force-stop dev.tien.sudoku` stops the app process but preserves its private data. Use it to verify process restoration. Do **not** run `adb shell pm clear dev.tien.sudoku` or uninstall the app to simulate process death: those erase local progress/settings. A genuinely fresh install should use a separate test device/profile with no existing project data. Do not clear personal data without explicit owner authorization.

## Current runtime boundary

The worker has no attached Android device. `adb devices -l` returned an empty device list; the emulator was not launched due the host's memory constraint. Launch, gameplay visual/usability, TalkBack, Room transaction execution, DataStore file persistence, process-death restore and offline runtime behavior remain open. The M06 report records host-side compile/test/build results; `QA_CHECKLIST.md` is the device runbook.
# M11 progression and migration coverage

- JVM unit tests cover XP/mode bonuses, level thresholds including large XP values, UTC streak date boundaries, achievement conditions with zero fabricated legacy evidence, tutorial deduction objectives, history filtering/sorting and statistics presentation state.
- Room Android instrumentation sources cover idempotent completion rewards, daily bonus replay, attempt replacement/abandonment, migration 3→4, and the full v1→v4 migration chain. They are not counted as executed merely because the instrumentation APK compiles.
- Schema exports 1–4 are retained. No destructive migration fallback exists. Connected migration execution is still required to validate actual SQLite schema transactions.
- Statistics use completed history for all-time time records, but the denominator for win rate and attempt charts is only the v4 attempt ledger. This intentionally excludes historical records without reliable unsuccessful/abandoned attempt data.
