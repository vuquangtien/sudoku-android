# M10 Report — Premium Visual Design and Game Feel

**Status:** M10_PARTIAL — implementation and host verification completed; Android runtime gate remains open.

## M09 checkpoint and requested coverage

The dedicated repository root is `/home/tien/sudoku-android`. Before M10 edits, M09 was checkpointed locally as `931e80825a2c6c94a0c1496cb917c5051932e01f` (`Preserve Sudoku M09 candidate`). No push occurred. Canonical M02 generation evidence and the M03 holdout were not modified; their current SHA-256 values are respectively `788f733c3332ad7c4b56591940926bdd6396e7b286861e67ef73b0ec7ae163ef` and `3179a980c084b983ffecbb771d9e31c69b36dcc486c3f7ce59167ec52bad887d`.

- **Training Mode:** `GameSession.trainingGuidance` provides inline guidance tied to selection, legal candidates, notes and entered values. `GameSessionTest.trainingGuidanceChangesWithSelectedCellNotesAndEnteredValue` covers those transitions. It is not a staged tutorial with multiple objectives, checkpoints and completion validation. That M09 request remains partially incomplete.
- **Hints:** the pure engine implements Naked Single, Hidden Single and Naked Pair explanations. A solution-based hint is clearly labeled when logical deduction is unavailable or the board conflicts with the known solution. Naked Pair explains candidate elimination but does not edit the board; the game screen does not visually mark every involved cell. Device usability remains unverified.
- **Mode boundaries:** `GameSessionTest.modeRulesShareSessionAndEnforceTimeAndMistakeLimits`, `dailySeedIsStableByUtcDateAndDifficulty`, `GameViewModelTest.dailyModeUsesDateSeedAndPersistsModeInCreatedSession`, `survivalFailureIsRecordedOnceAndStopsGameplay` and `completionEmitsOneResultEffectAndLocksGameplay` cover Daily determinism, timer expiry, Survival limits, single terminal effects and terminal locking. Android Room transaction and mode restoration behavior remains unexecuted on a device.

## M10 implementation

- Added a persisted Material 3 palette choice: Classic Light, Classic Dark, Ocean, Forest, Warm Paper and High Contrast. System/Light/Dark remains available for adaptive palettes. Invalid DataStore palette strings fall back to Classic Light.
- Added persisted Sound, Vibration and Reduced Motion settings. All default off. Reduced Motion disables cell/progress/navigation transitions and victory particle movement.
- Added short original generated WAV cues for cell selection, correct/incorrect entry, notes, hints, unit completion, victory and failure. One app-composition-scoped SoundPool loads the clips and releases on disposal. Semantic ViewModel events, rather than recomposition, trigger feedback.
- Added lightweight animated cell selection/highlights, digit and manual-note changes, solution mismatch tint, correct row/column/box tint, progress bar and route transitions. Time Attack receives a warning surface at 30 seconds; Survival retains an explicit counter and remaining markers.
- Result labels distinguish Daily Challenge completion, personal best, Time Attack expiration and Survival failure. A fixed 18-particle victory effect runs once per saveable result-session state.
- Refined six mode cards with distinct compact marks and selected outlines. No new dependency or network permission was added.
- Updated DataStore instrumentation coverage for palettes, audio/haptic toggles, reduced motion and invalid persisted palette fallback; expanded Settings navigation semantics assertions. Added a JVM test for semantic event-to-audio cue mapping.

The detailed implementation matrix is in `docs/M10_FEATURE_MATRIX.md`; tokens, palette behavior, animation bounds, accessibility and audio lifecycle are described in `docs/DESIGN_SYSTEM.md`. The source checksum inventory is `reports/m10/source-checksums.sha256`.

## Verification evidence

Environment used the existing JDK 25, Gradle 9.7.0 and Android SDK API 37; no version changes were made. Commands were run in order with `--no-daemon --max-workers=2`:

| Command | Result | Evidence |
|---|---|---|
| `./gradlew :sudoku-engine:test --no-daemon --max-workers=2` | Exit 0 | 51 tests, 0 failures, 0 skipped; Gradle reported tasks UP-TO-DATE because engine source was unchanged. |
| `./gradlew :app:testDebugUnitTest --no-daemon --max-workers=2` | Exit 0 | 51 tests, 0 failures, 0 skipped. Includes the M10 feedback mapping and Training guidance regression tests. |
| `./gradlew :app:assembleDebug --no-daemon --max-workers=2` | Exit 0 | Genuine debug APK produced. |
| `./gradlew :app:lintDebug --no-daemon --max-workers=2` | Exit 0 | Zero errors; five existing dependency-version warnings and two informational hints. |
| `./gradlew :app:assembleDebugAndroidTest --no-daemon --max-workers=2` | Exit 0 | Instrumentation APK compiled; 11 test methods present. They did not execute. |

`git diff --check` produced no whitespace errors. `local.properties` is Git-ignored. A credential-pattern scan across app source and Gradle configuration returned no matches. `apkanalyzer` confirmed current `GameScreen` classes in the candidate DEX. APK resource listing contains all eight `res/raw/sudoku_*.wav` cues.

## Candidate APK

- Path: `app/build/outputs/apk/debug/app-debug.apk`
- Application ID: `dev.tien.sudoku`
- Version: `1` / `0.1.0`
- Size: 14,022,670 bytes
- SHA-256: `6597b0fa0c529ef6f35518860e3f172277fe136db6109359879517f87d341ed7`
- Signature: verified; Android debug certificate; APK Signature Scheme v2 present.

## Runtime and remaining limitations

`adb devices -l` ran in the host environment and returned an empty attached-device list. Connected instrumentation, installation, launch, screenshots, theme/audio/haptic behavior, TalkBack, contrast, font scaling, layout, offline operation, performance, persistence and process-death recovery are **NOT RUN**. No emulator was started. Compose previews or APK packaging are not treated as runtime evidence.

M06_PARTIAL, M08_PARTIAL and M09_PARTIAL remain unchanged pending their outstanding runtime obligations. M10 also remains partial until real-device review. No M10 commit was made. The M09 incomplete tutorial and hint-cell highlighting items remain explicitly visible above.

## M11 proposal (for Director review only)

1. Review and approve a narrowly scoped M11 progression model before implementation.
2. Add schema migration only after defining XP, achievements, streak eligibility and attempt-denominator semantics; preserve all historical data and never fabricate missing history.
3. Derive calendar, best records and aggregates from real persisted results.
4. Add migration-chain tests, repository tests and navigation/UI tests before polishing progression screens.
5. Retain the M06 device gate for process-death recovery, Room/DataStore behavior, accessibility, screenshots and runtime stability.

No M11 implementation was started.
