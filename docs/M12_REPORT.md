# M12 Final Integration and Acceptance Report

**Status: M12_PARTIAL.** Host-side implementation and build evidence are available. Android runtime, connected instrumentation, process-death recovery, actual Room migration execution, DataStore-on-device persistence, TalkBack and rendered screenshots remain unverified because ADB could not create its local server listener in this restricted worker (`Operation not permitted`). No emulator was launched.

## Preservation and provenance

- Repository root: `/home/tien/sudoku-android` (independent Git repository; parent `/home/tien` not modified).
- M11 checkpoint: `1958031a8974f97a994bafe7f17d694f5261da72`, message `Preserve Sudoku M11 progression candidate`.
- M11 source, Room schema v4 and reports are committed. M12 runbook, helper script and final verification report are separate uncommitted delivery documents; no M12 source feature change was made.
- The previously approved M06 bundle and APK under `/var/backups/sudoku-android/` were verified against their existing `SHA256SUMS`; both checks returned `OK`. No existing backup was overwritten.
- Created and verified M11 backups: `/var/backups/sudoku-android/sudoku-android-m11-1958031a.bundle` (full history, `HEAD` points to `1958031a8974f97a994bafe7f17d694f5261da72`) and `/var/backups/sudoku-android/sudoku-debug-m11-47374931.apk`. Their non-overwriting manifest is `/var/backups/sudoku-android/SHA256SUMS-m11-1958031a`; `sha256sum -c` passed for both and `git bundle verify` passed. Checkpoint identity is stored in `/var/backups/sudoku-android/CHECKPOINT_M11_1958031a.txt`.
- Room schema exports 1, 2, 3 and 4 are present and preserved.
- Canonical generation artifacts are unchanged: M02 CSV SHA `788f733c3332ad7c4b56591940926bdd6396e7b286861e67ef73b0ec7ae163ef`; M03 holdout SHA `3179a980c084b983ffecbb771d9e31c69b36dcc486c3f7ce59167ec52bad887d`.

## Candidate artifact

- APK: `app/build/outputs/apk/debug/app-debug.apk`
- Application ID: `dev.tien.sudoku`; version `1` / `0.1.0`.
- Size: 14,395,315 bytes.
- SHA-256: `47374931b158ca0005efd39839f13d41821ba1451320d310333941b3d118de88`.
- Android debug signer verified; APK Signature Scheme v2 verified.
- M11 checksum manifests: `reports/m11/apk.sha256` and `reports/m11/source-checksums.sha256`.
- M12 source, exported schema, test, documentation, script and candidate checksum inventory: `reports/m12/source-checksums.sha256` (verified after final edits).
- The staged M06 backup APK is an earlier candidate and must not be confused with this M11 APK.

## Host-side regression evidence

Final application source was verified by these commands, sequentially, using the established JDK/SDK and `--no-daemon --max-workers=2`:

| Command | Exit | Result |
|---|---:|---|
| `./gradlew :sudoku-engine:test --no-daemon --max-workers=2` | 0 | 51 tests, no failures/errors/skips. Gradle marked test task UP-TO-DATE; the earlier M11 final run executed these tests. |
| `./gradlew :app:testDebugUnitTest --no-daemon --max-workers=2` | 0 | 59 tests, no failures/errors/skips. Gradle marked test task UP-TO-DATE; the earlier M11 final run executed these tests. |
| `./gradlew :app:assembleDebug --no-daemon --max-workers=2` | 0 | Candidate APK assembled; task UP-TO-DATE. |
| `./gradlew :app:lintDebug --no-daemon --max-workers=2` | 0 | 0 errors, 5 warnings and 3 hints. Task UP-TO-DATE; warnings are dependency update advice, no lint issue was suppressed. |
| `./gradlew :app:assembleDebugAndroidTest --no-daemon --max-workers=2` | 0 | Instrumentation APK compiled; 13 test methods present. Task UP-TO-DATE. |
| `./gradlew :app:connectedDebugAndroidTest --no-daemon --max-workers=2` | 1 | Did not start. Gradle could not determine a usable wildcard IP in the sandbox; ADB socket also fails with `Operation not permitted`. **No instrumentation test ran.** |

These host results do not establish real Android rendering, launch, database execution or accessibility. `adb devices -l` was attempted but ADB 37.0.3 could not open its local `smartsocket` listener in this sandbox (`Operation not permitted`). Connected instrumentation was not run in this worker.

## Device verification procedure

The owner-run script is [`scripts/m12_device_acceptance.sh`](../scripts/m12_device_acceptance.sh); detailed steps and manual cases are in [`M12_DEVICE_RUNBOOK.md`](M12_DEVICE_RUNBOOK.md) and [`QA_CHECKLIST.md`](QA_CHECKLIST.md). It requires an explicit `M12_DEVICE_SERIAL`, verifies the APK checksum, refuses to update an existing installation unless `M12_ALLOW_UPDATE=YES`, installs with `-r` (preserving app data), launches, captures a genuine Home screenshot, runs connected instrumentation and collects logs/reports. It never clears app data or uninstalls.

The runbook covers all six modes, difficulty selection, notes/automatic candidates/Undo/Redo, logical hints, five tutorials/checkpoints, timer/lifecycle, persistence, rewards/achievements, Daily streak/calendar, history/statistics/profile, six palettes, sound/haptics/animation/reduced motion, accessibility, process death, migrations and offline behavior. It also specifies genuine screenshot names and evidence collection. The owner should run it on a dedicated physical Android device or existing lightweight emulator; do not start multiple emulators on the 8 GB host.

## Defect register and feature review

No P0 or P1 defect was found by the final host-side tests/build/lint. This is not equivalent to a complete product review because runtime scenarios did not execute. P2 runtime risks remain open in [`DEFECT_REGISTER.md`](DEFECT_REGISTER.md).

Naked Pair visualization is implemented: the logical hint carries all involved cells, and the board outlines the two pair cells and affected target. Training also presents all relevant cells. This is confirmed by source inspection and host compilation; visual contrast and correctness on an actual rendered screen remain **NOT VERIFIED**.

M11 implemented six modes, Room v4 progression, 17 achievement conditions, XP/levels, Daily records/streaks, statistics/history, and five tutorial objectives. Migration 3→4 and the full chain have instrumentation source coverage and compile, but no migration was executed on-device. High-count achievements are verified through rules/tests and must not be fabricated as earned runtime data.

## Course alignment and delivery docs

Director-verified Lessons 1–9 are mapped to current source in `docs/COURSE_TRACEABILITY.md`. REST/Retrofit/Coil remain intentionally unused for the offline-first scope; this is not claimed as a lecturer requirement. The Vietnamese demo script, source guide, defense guide and report outline remain in `docs/DEMO_SCRIPT_VI.md`, `SOURCE_CODE_GUIDE_VI.md`, `DEFENSE_GUIDE_VI.md` and `REPORT_OUTLINE_VI.md`.

## Remaining acceptance blockers

1. Run connected instrumentation (13 compiled test methods) on an authorized Android device.
2. Install and launch this exact APK; perform all manual cases and obtain genuine screenshots.
3. Execute Room v1→v2, v2→v3, v3→v4 and v1→v4 migration scenarios; verify data/reward idempotency and legacy score handling.
4. Verify process-death restoration, DataStore persistence, timer, all modes and gameplay behavior.
5. Inspect crashes/ANRs, responsive layouts, increased font scale, TalkBack, sound/haptics, reduced motion and offline operation.
6. Update this report and the defect register with actual device, test count/results, logs and screenshots before final Director acceptance.

Until these execute, the release candidate is **not runtime-verified or release-ready**. M06, M08, M09, M10 and M11 remain PARTIAL; M12 remains M12_PARTIAL.
