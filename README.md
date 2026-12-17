# Sudoku Puzzle Game

An offline native Android Sudoku game for the IT4785/IT4785E Mobile Programming project. Dedicated repository: `/home/tien/sudoku-android`. Provisional application ID: `dev.tien.sudoku`; it does not claim an official HUST identity or affiliation.

## Current product scope

Implemented source/build scope includes Home, six-mode selection, gameplay, result, History, Statistics, Settings and Help. Modes are Classic; UTC date/difficulty-seeded Daily Challenge; configurable 3/5/10 minute Time Attack; Zen without solution-mismatch strikes; Survival with configurable 3/5/10 mismatch limits; and Training with interactive candidate guidance. Shared gameplay includes given protection, notes, bounded Undo/Redo, erase, logical/solution-based hints, auto candidates, configurable note cleanup, remaining digits, progress and completion feedback.

GameViewModel is the live source of gameplay state. It exposes immutable StateFlow and receives UI events. Sudoku generation is offline, deterministic by engine seed, backgrounded and cancellable. The pure Kotlin/JVM engine remains independent from Android and includes a logical hint advisor for Naked Single, Hidden Single and Naked Pair. Room schema v4 stores active snapshots including undo/redo and mode configuration, history, an attempt ledger, local XP, achievement progress, Daily completions and tutorial checkpoints; Preferences DataStore stores theme palette, sound, vibration, reduced-motion, visual feedback, automatic-candidate and note-cleanup choices. M10 adds six palettes, short locally synthesized audio cues, optional haptics, reduced-motion-aware transitions, animated cell/progress feedback and bounded victory particles. M11 adds 17 evidence-backed achievements, mode/difficulty XP, level progression, a UTC Daily calendar, attempt-based win rate, activity charts, history filters/sorting and a five-step interactive logic tutorial.

XP formula, level thresholds, achievement conditions, daily replay rewards and attempt/result semantics are documented in [`docs/PROGRESSION_SPEC.md`](docs/PROGRESSION_SPEC.md). These are internal product decisions, not lecturer requirements. Legacy results remain visible but are not retroactively turned into attempts, XP or achievements.

No backend, authentication, advertising, paid service, INTERNET permission or online play is included. Course networking content is not used because the app has no online product requirement. Internal difficulty levels are algorithmic proxies, not human-calibrated labels or official course requirements.

## Verification status

M08 modes, M09 advanced gameplay, M10 visual design and M11 progression each have milestone reports under `docs/`. M12 host-side verification and the outstanding device acceptance gate are in [`docs/M12_REPORT.md`](docs/M12_REPORT.md).

M10 checkpoint: `33da14ba939e53e812df5cb2391e28039eb5e54f`. M11 checkpoint: `1958031a8974f97a994bafe7f17d694f5261da72` (`Preserve Sudoku M11 progression candidate`). M11 is committed locally; M12 verification documentation remains uncommitted pending final review.

**Not yet runtime verified:** app installation/launch, connected Compose/Room/DataStore/migration tests, process-death restoration, TalkBack, adaptive layouts and offline use. The sandboxed ADB server could not open its local listener; no device was verified and no emulator was started. The owner runbook is [`docs/M12_DEVICE_RUNBOOK.md`](docs/M12_DEVICE_RUNBOOK.md), with a guarded helper at `scripts/m12_device_acceptance.sh`. M06, M08, M09, M10, M11 and M12 remain partial pending runtime gates.

Autosave sends meaningful mutations immediately to a bounded serialized writer. It has 32 queued entries, coalesces superseded snapshots for the same session, and retains ordered critical operations. Queue capacity bounds memory, not storage latency: if the database is slow or fails, a fixed maximum write delay or data-loss window cannot be guaranteed. UI state changes before durable database acknowledgement. Timer snapshots are offered every 15 seconds, but abrupt termination may lose an uncommitted mutation or elapsed time since the last committed snapshot. The app does not promise zero data loss.

## Verified toolchain baseline

| Component | Version |
|---|---|
| Android Studio | Rabbit 2, 2026.2.2 Patch 3 |
| JDK runtime | Android Studio JBR, OpenJDK 25.0.4.1 |
| Java/Kotlin bytecode | 17 |
| Gradle Wrapper | 9.7.0 |
| Android Gradle Plugin | 9.3.1 |
| Kotlin and Compose Compiler plugin | 2.4.21 |
| KSP | 2.3.12 |
| Compose BOM | 2026.09.00 |
| Room | 2.8.5 |
| Preferences DataStore | 1.3.0 |
| Android SDK | API 37.0 |
| Android Build Tools | 36.0.0 |
| minSdk / targetSdk | 26 / 37 |

Versions remain pinned; no major dependency upgrade was introduced for M05 or M06. M06 lint reported zero errors and five informational dependency-update suggestions.

## Environment setup

On this host:

```bash
export JAVA_HOME="/home/tien/android-studio/jbr"
export ANDROID_HOME="/home/tien/Android/Sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"
cd /home/tien/sudoku-android
```

If Android Studio has not created `local.properties`, set the local SDK path yourself:

```bash
printf 'sdk.dir=%s\n' "$ANDROID_HOME" > local.properties
```

`local.properties` is machine-specific and ignored by Git. Open `/home/tien/sudoku-android` as an existing Gradle project in Android Studio. JDK 25 runs Gradle here; the app bytecode target is Java 17.

The wrapper pins the official Gradle 9.7.0 distribution and SHA-256 `84fbba45c7f4c64abc77460e1c00f541e9f960e3c7ed2538f1ede19eacd873ae`.

## Build and tests

Run sequentially from the project root:

```bash
./gradlew --version
./gradlew projects --no-daemon --max-workers=2
./gradlew :sudoku-engine:test --no-daemon --max-workers=2
./gradlew :app:testDebugUnitTest --no-daemon --max-workers=2
./gradlew :app:assembleDebug --no-daemon --max-workers=2
./gradlew :app:lintDebug --no-daemon --max-workers=2
./gradlew :app:assembleDebugAndroidTest --no-daemon --max-workers=2
./gradlew :app:connectedDebugAndroidTest --no-daemon --max-workers=2
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`. The current M11 candidate path and SHA-256 are recorded in `docs/M11_REPORT.md`. APKs use the Android debug key and are not release-signed. Connected tests require an authorized attached Android device and remain NOT RUN.

Instrumentation APK: `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk`. To execute on an attached authorized device, run `./gradlew :app:connectedDebugAndroidTest --no-daemon --max-workers=2`. Compiling this APK does not mean its scenarios passed.

## Project structure

```text
app/                 Android app, Compose, ViewModels, Room, DataStore and tests
sudoku-engine/       Pure Kotlin/JVM Sudoku rules, solver, generator and tests
gradle/              Version catalog and pinned Gradle Wrapper
app/schemas/         Exported Room schema
docs/                Specification, design, test strategy and milestone reports
reports/m02/         Canonical seeded generation experiment
reports/m03/         Engine holdout evidence and checksum inventory
reports/m04/         M04 source checksum inventory
reports/m05/         M05 source checksum inventory
reports/m06/         M06 source checksum inventory
reports/m09/         M09 source checksum inventory
reports/m10/         M10 source checksum inventory
reports/m11/         M11 source checksum inventory
reports/m12/         M12 source inventory and device evidence when owner-run
```

Room schema is version 4. Migrations 1→2, 2→3 and 3→4 are registered without destructive fallback; exported schemas 1–4 are retained. Migration tests compile but have not run on an Android device.

## Course alignment and next steps

See [`docs/COURSE_TRACEABILITY.md`](docs/COURSE_TRACEABILITY.md) for Director-verified lesson mapping. The original course slide files have not been personally inspected by the implementation worker. Lesson 8 REST/Retrofit/Coil are taught but not added without a product need.

The M10 design tokens, palettes, motion and audio-resource policy are documented in [`docs/DESIGN_SYSTEM.md`](docs/DESIGN_SYSTEM.md). The six color palettes can be selected in Settings; Classic Light and Classic Dark are explicit, while Ocean, Forest, Warm Paper and High Contrast follow the selected System/Light/Dark mode.

M12 focuses on verification and defect closure, not new features. The outstanding checks include screen rendering, device navigation, Room/DataStore behavior, migrations, process death, TalkBack, screen sizes, offline behavior and crash/ANR inspection. No GitHub publishing or remote service is configured.

## Delivery and defense preparation

- [`docs/DELIVERY_CHECKLIST.md`](docs/DELIVERY_CHECKLIST.md): device gate and proposed local checkpoint/backup procedure (not executed).
- [`docs/DEMO_SCRIPT_VI.md`](docs/DEMO_SCRIPT_VI.md): 5–7 minute Vietnamese demo and shorter backup path.
- [`docs/SOURCE_CODE_GUIDE_VI.md`](docs/SOURCE_CODE_GUIDE_VI.md): implementation walkthrough in Vietnamese.
- [`docs/DEFENSE_GUIDE_VI.md`](docs/DEFENSE_GUIDE_VI.md): 45 source-grounded practice questions.
- [`docs/REPORT_OUTLINE_VI.md`](docs/REPORT_OUTLINE_VI.md): Vietnamese academic report outline; no instructor format is assumed.
- [`docs/PRESERVATION_HANDOFF.md`](docs/PRESERVATION_HANDOFF.md): candidate inventory, proposed local commit/bundle/APK backup commands and minimal owner device procedure.
- [`docs/M12_DEVICE_RUNBOOK.md`](docs/M12_DEVICE_RUNBOOK.md) and [`scripts/m12_device_acceptance.sh`](scripts/m12_device_acceptance.sh): guarded owner-run device verification; do not clear existing app data.
- [`docs/M12_REPORT.md`](docs/M12_REPORT.md): current final integration status, checksum and remaining acceptance blockers.
