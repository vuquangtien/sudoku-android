# Project Preservation and Owner Handoff

Prepared 2026-12-14. Project root `/home/tien/sudoku-android`. HEAD `51af70cb6b35aa86c5c2dbc1f171c906384c2f1a`. M06 remains partial pending real Android runtime verification.

This is an owner-run preservation plan. No commit, push, copy, deletion or publication was performed.

## Candidate and repository boundary

- Independent Git root verified as `/home/tien/sudoku-android`; do not stage from `/home/tien`.
- M04–M07 work remains uncommitted and preserved.
- Candidate APK: `app/build/outputs/apk/debug/app-debug.apk`, 13,750,106 bytes, SHA-256 `f6f240d43bdd539f4097482619c69c7e899f0a44c7442f3017c3e5b0222f434d`.
- Application ID/version: `dev.tien.sudoku`, version code 1, version name 0.1.0. Debug signature verified with APK Signature Scheme v2.
- M02 experiment `reports/m02/generation-experiment.csv`: SHA-256 `788f733c3332ad7c4b56591940926bdd6396e7b286861e67ef73b0ec7ae163ef`.
- M03 holdout `reports/m03/engine-holdout.csv`: SHA-256 `3179a980c084b983ffecbb771d9e31c69b36dcc486c3f7ce59167ec52bad887d`.
- M06 source/config inventory `reports/m06/source-checksums.sha256`: 69 entries; manifest SHA-256 `061cd951c862af5b6895f09e025e4c4e7bbb7089e9890e3e247d063c64e7aa3e`.

## Explicit checkpoint contents

All modified tracked and non-ignored untracked files below are in scope. Existing committed HEAD history is also retained. In particular, keep the existing `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties`, full `sudoku-engine/`, M00–M03 docs, all tracked evidence in `reports/m02/` and `reports/m03/` (including intermediate generation experiments and holdout/checksum files), plus the new M04–M06 checksum inventories.

### Modified tracked files

```text
README.md
app/build.gradle.kts
app/src/androidTest/java/dev/tien/sudoku/ui/BasicNavigationTest.kt
app/src/main/java/dev/tien/sudoku/MainActivity.kt
app/src/main/java/dev/tien/sudoku/SudokuApplication.kt
app/src/main/java/dev/tien/sudoku/game/GameSession.kt
app/src/main/java/dev/tien/sudoku/ui/Navigation.kt
app/src/main/java/dev/tien/sudoku/ui/screens/DifficultyScreen.kt
app/src/main/java/dev/tien/sudoku/ui/screens/GameResultScreen.kt
app/src/main/java/dev/tien/sudoku/ui/screens/GameScreen.kt
app/src/main/java/dev/tien/sudoku/ui/screens/HomeScreen.kt
app/src/main/java/dev/tien/sudoku/ui/theme/Theme.kt
app/src/main/java/dev/tien/sudoku/ui/viewmodel/GameViewModel.kt
app/src/test/java/dev/tien/sudoku/game/GameSessionTest.kt
app/src/test/java/dev/tien/sudoku/ui/viewmodel/GameViewModelTest.kt
build.gradle.kts
docs/ARCHITECTURE.md
docs/COURSE_TRACEABILITY.md
docs/TEST_STRATEGY.md
gradle/libs.versions.toml
```

### New source, tests and Room schema

```text
app/schemas/dev.tien.sudoku.data.room.SudokuDatabase/1.json
app/src/androidTest/java/dev/tien/sudoku/data/DataStorePersistenceIntegrationTest.kt
app/src/androidTest/java/dev/tien/sudoku/data/RoomPersistenceIntegrationTest.kt
app/src/main/java/dev/tien/sudoku/data/GameRepository.kt
app/src/main/java/dev/tien/sudoku/data/room/Daos.kt
app/src/main/java/dev/tien/sudoku/data/room/Entities.kt
app/src/main/java/dev/tien/sudoku/data/room/EntityMapper.kt
app/src/main/java/dev/tien/sudoku/data/room/RoomGameRepository.kt
app/src/main/java/dev/tien/sudoku/data/room/SudokuDatabase.kt
app/src/main/java/dev/tien/sudoku/data/settings/SettingsRepository.kt
app/src/main/java/dev/tien/sudoku/game/GameSessionSnapshot.kt
app/src/main/java/dev/tien/sudoku/ui/screens/HelpScreen.kt
app/src/main/java/dev/tien/sudoku/ui/screens/HistoryScreen.kt
app/src/main/java/dev/tien/sudoku/ui/screens/SettingsScreen.kt
app/src/main/java/dev/tien/sudoku/ui/screens/StatisticsScreen.kt
app/src/main/java/dev/tien/sudoku/ui/viewmodel/InsightsViewModels.kt
app/src/test/java/dev/tien/sudoku/data/room/GameEntityMapperTest.kt
app/src/test/java/dev/tien/sudoku/ui/viewmodel/InsightsViewModelsTest.kt
```

### New reports and M07 preparation

```text
docs/DEFECT_REGISTER.md
docs/DEFENSE_GUIDE_VI.md
docs/DELIVERY_CHECKLIST.md
docs/DEMO_SCRIPT_VI.md
docs/M04_REPORT.md
docs/M05_REPORT.md
docs/M06_REPORT.md
docs/PRESERVATION_HANDOFF.md
docs/QA_CHECKLIST.md
docs/REPORT_OUTLINE_VI.md
docs/SOURCE_CODE_GUIDE_VI.md
reports/m04/source-checksums.sha256
reports/m05/source-checksums.sha256
reports/m06/source-checksums.sha256
```

The credential-pattern scan found no matches in source/config. No machine-specific SDK path was found in source/build configuration. `local.properties` is ignored by `.gitignore`; generated `.gradle/` and `build/` directories are ignored; no APK/AAB is Git-tracked. Keep the exported Room schema and the experiment/checksum evidence listed above. Do not include local signing keys or Android Studio local metadata.

## Proposed local checkpoint

**Exact commit message:** `Preserve Sudoku M04-M07 delivery candidate`

The following commands are prepared for the owner and have not been run. Inspect every staged path/diff before committing.

```bash
cd /home/tien/sudoku-android
git rev-parse --show-toplevel
git status --short
git diff --check
git add -A
git diff --cached --check
git diff --cached --stat
git diff --cached
# Only after owner review/authorization:
git commit -m "Preserve Sudoku M04-M07 delivery candidate"
```

`git add -A` must be run only from the verified Sudoku root, never `/home/tien`. Ignored local SDK configuration and build outputs should remain excluded.

## Proposed verified Git bundle

Run only after the authorized commit. A bundle contains committed history, not uncommitted work.

```bash
cd /home/tien/sudoku-android
git bundle create /tmp/sudoku-android-M04-M07.bundle --all
git bundle verify /tmp/sudoku-android-M04-M07.bundle
git bundle list-heads /tmp/sudoku-android-M04-M07.bundle
git clone --bare /tmp/sudoku-android-M04-M07.bundle /tmp/sudoku-android-bundle-verify.git
git --git-dir=/tmp/sudoku-android-bundle-verify.git rev-parse HEAD
git rev-parse HEAD
```

Compare the two HEAD hashes. `/tmp` is temporary; after verification, move the bundle to owner-controlled durable offline storage outside the parent `/home/tien` repository. Do not publish it.

## Proposed separate APK backup

The APK is ignored build output and is not in the Git bundle. Copy and validate it separately:

```bash
cd /home/tien/sudoku-android
mkdir -p /tmp/sudoku-android-preservation
install -m 0644 app/build/outputs/apk/debug/app-debug.apk \
  /tmp/sudoku-android-preservation/sudoku-debug-f6f240d43bdd539f.apk
sha256sum /tmp/sudoku-android-preservation/sudoku-debug-f6f240d43bdd539f.apk
printf '%s  %s\n' \
  'f6f240d43bdd539f4097482619c69c7e899f0a44c7442f3017c3e5b0222f434d' \
  '/tmp/sudoku-android-preservation/sudoku-debug-f6f240d43bdd539f.apk' | sha256sum -c -
```

Expected final output is `OK`. The APK is separate from the bundle. `/tmp` may be cleared; move both verified artifacts to durable owner-controlled offline storage. The instrumentation APK may also be archived separately if wanted, but is not runtime evidence.

## Minimal owner installation and demo

Use an owner-authorized, preferably dedicated Android device/profile. Do not clear app data or uninstall an existing app without approval.

```bash
cd /home/tien/sudoku-android
adb devices -l
sha256sum app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell monkey -p dev.tien.sudoku 1
./gradlew :app:connectedDebugAndroidTest --no-daemon --max-workers=2
```

Confirm ADB state is `device` and the APK hash matches. Demonstrate Home → New Game/difficulty → value entry → Notes/Undo/Hint → pause/continue → completion/result → History/Statistics → persistent Dark theme. For process-death restore, use the dedicated test app/device and follow `docs/QA_CHECKLIST.md`; distinguish Activity recreation, force-stop and OS/process kill. Collect real screenshots/logs, with device/API/APK checksum recorded. Report connected tests only after actual execution.

```bash
mkdir -p reports/m06/device-evidence
adb logcat -d -s AndroidRuntime:E ActivityManager:I \
  > reports/m06/device-evidence/logcat-errors.txt
adb exec-out screencap -p > reports/m06/device-evidence/current-screen.png
```

Only treat these outputs as evidence after running them against the app and labeling capture conditions. Do not fill storage or corrupt user data to force persistence failure; use an isolated test-only fixture described in `docs/QA_CHECKLIST.md`.

## Key handoff paths

- APK: `app/build/outputs/apk/debug/app-debug.apk`
- Source code guide: `docs/SOURCE_CODE_GUIDE_VI.md`
- Defense guide: `docs/DEFENSE_GUIDE_VI.md`
- Demo script: `docs/DEMO_SCRIPT_VI.md`
- Report outline: `docs/REPORT_OUTLINE_VI.md`
- Runtime runbook: `docs/QA_CHECKLIST.md`
