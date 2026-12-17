# M12 Android Device Acceptance Runbook

**Status:** Prepared for an owner-operated Android device. No runtime checks have been executed by this restricted worker. Do not mark a step PASS until it is run and evidence is saved.

## Safety and device setup

Use a dedicated physical phone or a dedicated Android user/profile with USB debugging enabled. The host has about 8 GB RAM; prefer the phone or an already-running lightweight emulator, and do not start multiple emulators. Unlock the device and accept the ADB authorization prompt. Record model, Android/API version, resolution, density and font scale.

The runner refuses to update an already-installed `dev.tien.sudoku` unless `M12_ALLOW_UPDATE=YES` is explicitly set. Use that only after confirming this is a dedicated test profile and that its local saved game/settings may be carried forward. `adb install -r` preserves app data. The script never runs `pm clear`, uninstalls the application or clears logs.

On the device, run `adb devices -l` and note the exact serial in the `device` state. On the host, open a terminal outside the restricted worker sandbox:

```bash
export JAVA_HOME="/home/tien/android-studio/jbr"
export ANDROID_HOME="/home/tien/Android/Sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
cd /home/tien/sudoku-android
adb devices -l
```

First verify the APK identity without modifying the device:

```bash
sha256sum app/build/outputs/apk/debug/app-debug.apk
apkanalyzer manifest application-id app/build/outputs/apk/debug/app-debug.apk
apksigner verify --verbose app/build/outputs/apk/debug/app-debug.apk
```

Expected candidate SHA-256 is `47374931b158ca0005efd39839f13d41821ba1451320d310333941b3d118de88`; application ID is `dev.tien.sudoku`.

## Install, launch and instrumentation

Run from the dedicated test profile. `M12_DEVICE_SERIAL` must be explicitly supplied, preventing accidental use of an unrelated attached device:

```bash
M12_DEVICE_SERIAL="<serial from adb devices -l>" \
  scripts/m12_device_acceptance.sh
```

If and only if the package is already installed in that dedicated profile and its existing app data may be updated:

```bash
M12_DEVICE_SERIAL="<serial>" M12_ALLOW_UPDATE=YES \
  scripts/m12_device_acceptance.sh
```

The script verifies the candidate SHA, records device configuration, installs with `adb install -r`, launches, captures a genuine Home screenshot, runs `:app:connectedDebugAndroidTest`, stores the command output/exit code and collects filtered Logcat. The script never fabricates a screenshot or test result. Inspect its timestamped `reports/m12/device-*` output and the Gradle XML/HTML report before recording the executed test count.

If ADB reports `unauthorized` or `offline`, stop and resolve USB authorization/cable/driver issues. Do not change system security settings to bypass authorization.

## Manual feature acceptance

Use a fresh dedicated test profile for progression examples. Do not create fake production history or alter a personal installation. Save notes/results for each step.

| Area | Steps and expected behavior |
|---|---|
| First launch/navigation | Home shows no invented progress. Open mode selection, History, Statistics, Settings, Help and Profile/Progression; use system Back and return Home. |
| Classic mode/difficulty | Start Easy, Medium and Hard separately. The requested difficulty is shown, generation completes, all puzzles are playable, and givens cannot be changed. |
| Daily Challenge | Start the current UTC date/difficulty challenge, note the reset message, complete it, and inspect the calendar, streak and history. Replay the same date/difficulty: it counts as a new attempt, does not grant a second daily bonus, and can still set a faster personal best. Check behavior across a UTC date boundary if practical; do not set device time solely to claim a verified boundary. |
| Time Attack | Start a selected duration, verify countdown/warning, pause/resume and time-expiry failure. Failure should persist once, stop the timer and not appear as a victory. |
| Zen | Enter a solution mismatch; verify Zen-specific behavior and that completion still requires a valid solution. |
| Survival | Verify configured mistake limit, remaining indicators, exact failure boundary and no further mutation after failure. |
| Training mode | Start a Training game and verify its mode guidance/reward. Then open Profile → guided tutorial and complete each real objective: rules, candidate notes, Naked Single, Hidden Single and Naked Pair. Confirm checkpoint progress is saved after each step and survives restart. |
| Notes/candidates | Toggle pencil mode, enter/remove notes, enable automatic candidates in Settings and verify candidates derive from current legal moves. Enter/erase values, then Undo/Redo; notes follow the configured cleanup policy and restore consistently. |
| Undo/Redo | Make several changes, undo, redo, undo and branch with a new action. The redo branch should clear. Given cells remain protected. Mistake/hint totals and elapsed time are not refunded by undo/redo. |
| Hints | Request a Naked Single/Hidden Single when available and inspect the explanation. For Naked Pair, verify both pair cells and the elimination target are highlighted and the explanation does not silently alter the board. If logic cannot deduce a move, the fallback must say solution-based. |
| Timer/lifecycle | Pause/resume, background/foreground, rotate, close/reopen, force-stop and relaunch. Restored sessions start paused; time while paused/app-closed does not count. Verify timer remains stopped on a terminal game. |
| Process death | On the dedicated profile, create a saved game and background it. Record state, then use `adb -s "$M12_DEVICE_SERIAL" shell am kill dev.tien.sudoku` if available, relaunch and verify board, notes, undo/redo and counters. This is a controlled kill; distinguish it from rotation and ordinary force-stop. Never clear app data. |
| Completion/rewards | Complete a controlled puzzle. Verify one history row, one attempt transition, one XP award and one result. Trigger a repeated completion only through a controlled instrumentation test; verify idempotency. A later Daily replay may improve a best-time record without a duplicate bonus. |
| Profile/achievements | Verify level/XP calculation and progress bar against `PROGRESSION_SPEC.md`; check earned state and progress for the 17 definitions. Use JVM/Room tests for high thresholds such as 50 wins or one hour; do not fake unlocks or claim those thresholds were manually earned. |
| History/Statistics | Verify newest/oldest sorting, difficulty/mode filters, completed/failed outcomes, attempt denominator, win rate, mode/difficulty totals, best/average time, tracked mistakes/hints and UTC activity graph. Legacy results must not enter v4 win rate. |
| Themes/settings | Select System, Light, Dark and all six palettes. Toggle error feedback, highlights, automatic candidates, note cleanup, sound, vibration and reduced motion. Verify actual behavior and persistence after process restart. Restore the owner’s original accessibility/display settings after checks. |
| Accessibility/layout | Use TalkBack to reach cells, calendar dates, achievements and controls; check announcements, focus and conflict semantics. Test narrow portrait, landscape and increased font size. Confirm keypad and primary controls remain reachable and no horizontal overflow/clipping occurs. |
| Sound/haptics/animations | On real hardware, test enabled/disabled cues, vibration, reduced motion, cell/hint/terminal transitions and victory celebration. Check that restoration/recomposition does not replay effects unexpectedly. |
| Offline | With owner authorization on the dedicated test profile, disable network temporarily and test generation, all core gameplay, persistence, history, progression and settings. Restore network afterward. |
| Stability/performance | Rapid number/note/undo input, repeated pause/resume/navigation/new-game attempts and sustained play. Record duration and conditions. Inspect for crash, ANR, Room errors and coroutine exceptions; limited manual use is not a crash-free guarantee. |

High-count achievements cannot reasonably be unlocked in one manual session. Verify their exact condition/progress using `ProgressionRulesTest` and observe the gallery on device; never insert synthetic production rows to make a screenshot look populated.

## Migration, Room, DataStore and result evidence

Connected instrumentation includes `ModeMigrationTest` for v1→v2, v2→v3, v3→v4 and full v1→v4, plus actual Room completion/reward/attempt/Daily/tutorial queries and DataStore persistence scenarios. Run the script, then inspect the AndroidJUnitRunner report and device-specific Gradle reports. Migration fixture tests do not migrate a user’s personal database; do not point them at or replace a personal app database.

For an in-app persistence check, verify active session is restored paused and existing history/settings remain. Confirm legacy `scoreCalculated = false` rows still display score as unavailable and are excluded from progression attempt counts. Do not assert migration success from KSP schema generation or APK compilation alone.

## Genuine screenshots and Logcat

The runner captures Home only. For every screen below, navigate to it on the device and capture the unedited screenshot:

```bash
mkdir -p reports/m12/screenshots
adb -s "$M12_DEVICE_SERIAL" exec-out screencap -p > reports/m12/screenshots/01-home.png
```

Repeat with these filenames after arranging the actual state: `02-modes.png`, `03-difficulty.png`, `04-gameplay.png`, `05-notes.png`, `06-naked-pair-hint.png`, `07-paused.png`, `08-result.png`, `09-history.png`, `10-statistics.png`, `11-profile-calendar.png`, `12-achievements.png`, `13-training-tutorial.png`, `14-settings.png`, `15-help.png`, `16-dark-gameplay.png`. Screenshots with a win/achievement require actual completed evidence; do not alter app database to manufacture content.

Collect application-specific logs without clearing the device buffer:

```bash
adb -s "$M12_DEVICE_SERIAL" logcat -d -v threadtime \
  | grep -E 'dev\.tien\.sudoku|AndroidRuntime|FATAL EXCEPTION|ANR in' \
  > reports/m12/application-logcat.txt || true
```

Record device model/API/display/font configuration, APK checksum, test command and exit code, executed/skipped/failed test counts, screenshot names, and observed issues in `M12_REPORT.md` and `DEFECT_REGISTER.md`. Restore any device settings changed during testing.

## Data-safe distinctions

- Rotation/configuration recreation, force-stop, OS process death and app-data clearing are different tests.
- `adb shell am force-stop dev.tien.sudoku` stops the app and preserves its private data.
- `adb shell am kill dev.tien.sudoku` asks Android to stop the background process and preserves data.
- `adb shell pm clear dev.tien.sudoku`, uninstall, and clearing storage delete local saves/preferences. **Do not use these on existing user data without explicit approval.**
- Installing `-r` over the same signing key normally preserves data but updates the existing app. Use a dedicated profile or obtain owner approval first.
