# M12 Android QA Acceptance Checklist

This checklist is the pending on-device acceptance plan. On 2026-12-17 the restricted worker could not start ADB's local listener (`Operation not permitted`), so every device/runtime scenario below is **NOT RUN**. APK compilation, JVM tests, lint and Compose previews are not runtime evidence. See the expanded M12 procedure in [`M12_DEVICE_RUNBOOK.md`](M12_DEVICE_RUNBOOK.md).

## Device setup and APK identity

- [ ] On the phone, enable Developer options and USB debugging; connect by USB, unlock it, and accept the RSA debugging prompt for this host. Revoke authorization afterward if the owner prefers.
- [ ] Connect an owner-authorized Android phone or use a separate test profile/device; unlock it and approve USB debugging.
- [ ] Verify with `adb devices -l`; device state must be `device`, not `unauthorized` or `offline`.
- [ ] Record model, Android release, API level, resolution, density and font scale.
- [ ] Record tested APK SHA-256 and application ID. Current M11 candidate: `app/build/outputs/apk/debug/app-debug.apk`, SHA-256 `47374931b158ca0005efd39839f13d41821ba1451320d310333941b3d118de88`, application ID `dev.tien.sudoku`.
- [ ] Prefer a dedicated test installation/device. Installing over an existing app can interact with its local saved game and preferences.
- [ ] Do **not** run `pm clear`, uninstall, or clear app storage on a device containing user data without explicit approval. Those actions erase saved sessions, history and preferences.

## Install, launch and instrumentation

```bash
cd /home/tien/sudoku-android
adb devices -l
sha256sum app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell monkey -p dev.tien.sudoku 1
./gradlew :app:connectedDebugAndroidTest --no-daemon --max-workers=2
```

- [ ] APK installs and launches without a crash.
- [ ] Home and all primary destinations open.
- [ ] Connected Compose, Room and DataStore instrumentation scenarios execute and pass; record executed count, failures and device identity.
- [ ] Collect relevant logs. Do not clear device logs unless that is approved; if a clean log window is needed, save/export current logs first.

## Manual gameplay and persistence

- [ ] Start EASY, MEDIUM and HARD games; observe responsive generation and correct requested difficulty.
- [ ] Enter digits, inspect/select cells, and verify givens cannot be changed.
- [ ] Verify rule-conflict feedback and settings-controlled highlighting.
- [ ] Toggle notes, erase, undo, and request hints; verify notes and counters follow documented behavior.
- [ ] Pause/resume and background/foreground. Confirm the timer stops while paused or in the background.
- [ ] Restart/replace an unfinished game and verify confirmation and persistence ordering.
- [ ] Complete a controlled puzzle; verify one result record, result screen, history ordering and statistics.
- [ ] Abandon a game; verify it is not recorded as a victory.
- [ ] Rotate the device and change font scale; verify no clipped primary controls or horizontal overflow.
- [ ] Close and reopen; verify the saved game returns paused with board, notes, counters and elapsed time.
- [ ] Force-stop and relaunch with `adb shell am force-stop dev.tien.sudoku`; this kills/stops the app but is distinct from OS-driven process death. It does not clear app data.
- [ ] For a process-death check, background the app and, only on the dedicated test installation, use `adb shell am kill dev.tien.sudoku` if Android permits. Relaunch and verify snapshot restore. Record that this is a test-induced kill, not a natural low-memory kill.
- [ ] Complete a game and reopen; verify completed games are not restored as active.
- [ ] Verify history dates, difficulty filters, best/average times, total time, mistake/hint aggregates and reactive updates.
- [ ] Change System/Light/Dark theme and feedback/highlight preferences; restart and verify persistence.
- [ ] With owner authorization, disable network access temporarily and verify core play, generation, history and settings work offline; restore the original network setting afterward.

## Visual, accessibility and stability review

- [ ] Capture genuine screenshots for Home, difficulty, gameplay, gameplay with notes, paused game, result, history, statistics, settings, help and dark gameplay.
- [ ] Store originals under `reports/m06/screenshots/` and record device configuration; do not substitute previews or edited mockups.
- [ ] Inspect board readability, 3×3 borders, given/editable distinction, selected-cell visibility, notes, number-pad ergonomics, contrast, empty/error states and dialogs.
- [ ] Test portrait, landscape, narrow width and increased system font size.
- [ ] Use TalkBack to navigate cells and controls; verify cell position/value/editability/conflict semantics and icon labels.
- [ ] Exercise rapid input, notes/undo, repeated pause/resume, repeated navigation and several new games.
- [ ] Inspect Logcat for `FATAL EXCEPTION`, ANR, database errors and unhandled coroutine failures. Record duration and conditions; a limited session does not prove crash-free production behavior.
- [ ] Inspect app responsiveness during generation and rapid saves; do not infer mobile performance from desktop generation timings.

## Backpressure and failure-path checks

- [ ] During rapid number/note/undo changes, observe that cell interaction stays responsive and the saving indicator/error is truthful. Source review found `trySend` is non-suspending and Room work runs on the repository I/O dispatcher; only a real device run can assess perceived responsiveness.
- [ ] Verify that queue-pressure recovery persists the newest session and that an older queued install does not replace it. The deterministic queue-order regression passes in the current app JVM suite; real Room responsiveness still requires device testing.
- [ ] Verify a real database failure shows an error and that completion waits for explicit retry. Existing deterministic fake-repository tests cover the ViewModel branch. The production UI has no safe fault-injection switch, so do not simulate failure by filling storage or corrupting a user's database. If device UI behavior must be demonstrated, use a test-only failing repository fixture in an isolated instrumentation build and clearly identify it as test instrumentation.
- [ ] Confirm Room completion transaction and duplicate-result behavior with the provided Room integration scenarios on the device; fake-repository tests alone do not verify transaction semantics.

## Safe lifecycle command notes

`adb shell am force-stop dev.tien.sudoku` stops the application process and prevents background execution until the app is launched again. It does not delete local data. `adb shell pm clear dev.tien.sudoku` and uninstalling the app remove application data and must not be used on a device with user data unless the owner explicitly approves. Rotation and Activity recreation are not equivalent to process death.

When a device is available, capture commands, exit codes, test reports, logs and screenshots before marking any item PASS. Until then, all device items remain NOT RUN.
