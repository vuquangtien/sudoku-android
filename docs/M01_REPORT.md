# M01 Recovery Report — Project Foundation & Build Environment

**Report status: `M01_PARTIAL`** — all build-side exit criteria are verified. Device launch and connected instrumentation were not run because no physical device is connected and the available emulator requires more memory than this host can safely dedicate. This runtime exception is submitted for Project Director review; M02 has not started.

## 1. Executive summary

Recovered the Android build environment and produced a real, signed debug APK. The independent repository now has a verified Gradle 9.7.0 Wrapper, an Android app module and a pure Kotlin/JVM engine module. Both unit test tasks pass (3 engine tests and 1 ViewModel state-transition test), Android lint exits successfully with five version-update warnings, and the debug APK signature and metadata were inspected.

The M01 app has a Material 3 light/dark theme, Home navigation, Game/Statistics/Settings placeholders, immutable ViewModel state and a compiled Compose navigation instrumentation test. Sudoku gameplay and persistence remain future work. The app has not been launched on a device, and the instrumentation test has not been executed on a device.

## 2. Repository boundary and integrity

- **Absolute project path:** `/home/tien/sudoku-android`
- **Verified Git root:** `/home/tien/sudoku-android` (`git rev-parse --show-toplevel` from the project)
- **Local Git state:** branch `main`, no commits; nothing staged or committed.
- **Parent repository:** `/home/tien` was not used as the Sudoku repository. `git -C /home/tien diff --exit-code --` returned success, so tracked parent files have no diff. No parent history, branch, configuration or tracked file was changed. The parent already contains unrelated untracked items; the project directory appears there as a nested repository.
- No push, publish, reset, rebase, clean, pull, stash, broad staging or `sudo` action was performed.
- `local.properties` points to `/home/tien/Android/Sdk` and is ignored by `.gitignore` (`git check-ignore -v local.properties` confirmed the rule).

The six M00 source documents remain in `/home/tien/docs`. Their copies were checksum-matched at copy time. The project copy of `COURSE_TRACEABILITY.md` was subsequently updated to record the Project Director's verified lesson summaries; the original source file remains unchanged. No M00 specification was overwritten at the source.

## 3. Environment audit

| Item | Verified result |
|---|---|
| OS / architecture | Debian GNU/Linux 13 (Trixie), x86_64 |
| Android Studio | Rabbit 2, 2026.2.2 Patch 3 |
| JDK | `/home/tien/android-studio/jbr`, OpenJDK/Javac 25.0.4.1 |
| Gradle runtime | Gradle 9.7.0 Wrapper, running on JDK 25.0.4.1 |
| Android SDK | `/home/tien/Android/Sdk` |
| SDK platform | `platforms/android-37.0`; metadata reports API 37.0, extension level 22 |
| Build Tools | `build-tools/36.0.0` |
| Platform Tools | `platform-tools` 37.0.3; ADB 1.0.41 |
| Command-line Tools | `cmdline-tools/latest`, package revision 24.0 |
| SDK licenses | A `licenses/android-sdk-license` file exists. No license was accepted during this work. |
| Emulator | Emulator 37.3.10; AVD `Medium_Phone_API_37.0` and API 37.0 Play Store x86_64 image exist. |
| Connected devices | `adb devices -l` on the host returned an empty device list. |

The SDK manager launcher now delegates to a replacement Android CLI and attempted a download from `dl.google.com`; name resolution failed in the worker environment. It printed `unknown (Android CLI)` while returning exit code 0, so its version is **not verified**. The installed platform/build-tools versions above were verified directly from their `source.properties` files. This SDK manager CLI issue did not block Gradle compilation or packaging.

Gradle cannot identify a usable wildcard IP inside the restricted worker sandbox. The Wrapper distribution and Gradle build commands were therefore run in the approved host context; no system-wide environment or shell startup files were edited. Build commands used session-local `JAVA_HOME`, `ANDROID_HOME`, `ANDROID_SDK_ROOT` and `PATH` values.

## 4. Version matrix and compatibility decisions

| Component | Selected and verified version | Result / rationale |
|---|---|---|
| JDK runtime | OpenJDK 25.0.4.1 | Gradle 9.7.0 reports this as its launcher and daemon JVM. |
| Java/Kotlin output | 17 | Explicit bytecode/source target in both modules. The engine no longer requests an unavailable JDK 17 toolchain; JDK 25 compiles the Java 17 target. |
| Gradle | 9.7.0 | Wrapper generated with the genuine official distribution and checksum-pinned. |
| Android Gradle Plugin | 9.3.1 | Pinned; project configuration, Android compilation and packaging all succeeded. AGP built-in Kotlin and the Kotlin Compose plugin caused no build conflict. |
| Kotlin | 2.4.21 | Pinned in the version catalog. |
| Compose Compiler Gradle plugin | 2.4.21 | Kept aligned with the Kotlin compiler version. |
| Compose BOM | 2026.09.00 | Adjusted from 2026.12.00 after actual AAR metadata rejected API 37.0. BOM 2026.09.00 resolves Foundation 1.12.1, whose published metadata requires compile SDK 37.0 and AGP 9.1.0+. |
| Android SDK | API 37.0 platform; `compileSdk = 37`, `targetSdk = 37` | Installed platform is API 37.0, not API 37.1. |
| Android Build Tools | 36.0.0 | Installed and used by successful APK packaging. |
| `minSdk` | 26 | Internal project choice, not a lecturer requirement. |
| App ID | `dev.tien.sudoku` | Provisional project-specific value; no university affiliation is claimed. |

The original Compose BOM 2026.12.00 resolved Compose 1.13.1, and Android's AAR metadata check reported six dependencies requiring compile SDK 37.1. Because only API 37.0 is installed and no SDK license interaction was authorized, I changed only the BOM pin to 2026.09.00. The official Google Maven POM maps that BOM to Compose Foundation 1.12.1; the 1.12.1 AAR metadata says `minCompileSdk=37`, `minCompileMinorSdk=0`, and `minAndroidGradlePluginVersion=9.1.0`. The app then passed the same metadata check and built.

Official compatibility references:

- [Gradle 9.7.0 Java compatibility](https://docs.gradle.org/9.7.0/userguide/compatibility.html) documents supported Java runtimes; the actual Wrapper output shows JDK 25.0.4.1 in use.
- [Kotlin Gradle compatibility](https://kotlinlang.org/docs/gradle-configure-project.html) lists Kotlin 2.4.21 support through Gradle 9.7.0 and AGP 9.3.1.
- [Android Gradle Plugin 9.3 release notes](https://developer.android.com/build/releases/agp-9-3-0-release-notes) cover its API 37 support, Gradle baseline and JDK requirement.
- [Compose Foundation release notes](https://developer.android.com/jetpack/androidx/releases/compose-foundation) identify the 1.13.1 release; its SDK 37.1 requirement was also caught by the build's AAR metadata validation.
- [Google Maven POM for Compose BOM 2026.09.00](https://dl.google.com/dl/android/maven2/androidx/compose/compose-bom/2026.09.00/compose-bom-2026.09.00.pom) and [Foundation 1.12.1 AAR](https://dl.google.com/dl/android/maven2/androidx/compose/foundation/foundation-android/1.12.1/foundation-android-1.12.1.aar) were inspected directly.
- [Official Gradle 9.7.0 distribution checksum](https://services.gradle.org/distributions/gradle-9.7.0-bin.zip.sha256).

The version catalog also pins Activity Compose 1.13.0, Lifecycle 2.11.1, Navigation Compose 2.10.2, Coroutines 1.11.0, Room 2.8.5 and Preferences DataStore 1.3.0. Room and DataStore remain version-catalog entries only; M01 does not add persistence code or unnecessary runtime dependencies.

## 5. Changes made during recovery

### Gradle Wrapper

- Downloaded `gradle-9.7.0-bin.zip` from the official Gradle distribution endpoint.
- Verified the distribution with `sha256sum -c`; result: `OK`.
- Verified SHA-256: `84fbba45c7f4c64abc77460e1c00f541e9f960e3c7ed2538f1ede19eacd873ae`.
- Generated authentic `gradlew`, `gradlew.bat` and `gradle/wrapper/gradle-wrapper.jar` using that distribution.
- Pinned the same URL and `distributionSha256Sum` in `gradle/wrapper/gradle-wrapper.properties`.
- `./gradlew --version` fetched and verified the wrapper distribution and reported Gradle 9.7.0 successfully.

### Build configuration and app skeleton

- Kept the two-module `:app` and `:sudoku-engine` structure.
- Retained Java/Kotlin target 17. Removed the engine's `jvmToolchain(17)` requirement because the verified host has JDK 25, not a separate JDK 17 installation. Both modules now declare target 17 explicitly.
- Set memory-conscious Gradle settings: `-Xmx1536m`, `org.gradle.workers.max=2`, and `org.gradle.parallel=false`.
- Changed only the Compose BOM version to 2026.09.00 for the installed SDK API 37.0.
- Moved `windowLightNavigationBar` to API 27+ resource variants to resolve NewApi lint errors without raising `minSdk`.
- Added a small vector launcher icon to clear the missing application icon warning.
- Updated the Compose instrumentation test to use `androidx.compose.ui.test.junit4.v2.createAndroidComposeRule`; it recompiles without the earlier deprecation warning.
- No Sudoku engine, gameplay, database, or settings features were added in this recovery.

## 6. Implemented M01 functionality

- MainActivity and Sudoku application entry point.
- Material 3 light and dark theme resources.
- Home navigation to Game, Statistics and Settings placeholders and back navigation.
- ViewModel exposes immutable UI state using StateFlow and updates it from a one-way event.
- Pure Kotlin/JVM `sudoku-engine` module with a board-cell coordinate model and unit tests; it has no Android framework dependency.
- One Compose instrumentation test source that exercises Home → each placeholder → Home.
- Launcher icon, API-qualified system navigation-bar appearance, Android manifest and app label.

These placeholder screens do not represent completed product features. No internet permission, backend, account, advertising, paid service, Room database or DataStore behavior was added.

## 7. Build, test and static analysis evidence

All Gradle commands below ran from `/home/tien/sudoku-android`, using the verified JDK/SDK paths and the Wrapper. Gradle build commands used `--no-daemon --max-workers=2`. Wall times are approximate command wall-clock observations.

| Exact command | Exit | Observed result | Approx. time |
|---|---:|---|---:|
| `./gradlew --version` | 0 | Wrapper fetched checksum-pinned distribution; Gradle 9.7.0, JVM 25.0.4.1. | 7 s |
| `./gradlew projects --no-daemon --max-workers=2` | 0 | Root and both `:app`, `:sudoku-engine` modules configured. | 50 s (first plugin resolution) |
| `./gradlew :sudoku-engine:test --no-daemon --max-workers=2` | 0 | **3 tests, 0 failures/errors/skips.** XML result under `sudoku-engine/build/test-results/test/`. | 8 s final run |
| `./gradlew :app:testDebugUnitTest --no-daemon --max-workers=2` | 0 | **1 test, 0 failures/errors/skips.** `togglePauseEmitsNewImmutableUiState`. | 13 s final run |
| `./gradlew :app:assembleDebug --no-daemon --max-workers=2` | 0 | **BUILD SUCCESSFUL**; genuine debug APK created. | 11 s final run |
| `./gradlew :app:lintDebug --no-daemon --max-workers=2` | 0 | **BUILD SUCCESSFUL**, zero lint errors and five version-update warnings. | 14 s final run |
| `./gradlew :app:assembleDebugAndroidTest --no-daemon --max-workers=2` | 0 | Instrumentation APK and test source compiled successfully. | 15 s after test API update |
| `./gradlew :app:connectedDebugAndroidTest --no-daemon --max-workers=2` | — | **NOT RUN**: no physical device connected; emulator was not booted due to its memory requirement. | — |

The three engine tests cover invalid coordinates, flat-index round trips and invalid flat indices. The ViewModel test verifies that a pause event emits new immutable UI state. These are actual executed tests, not test-source counts.

### Lint warnings

The final `lintDebug` HTML, XML and SARIF reports are under `app/build/reports/`. Lint reports five warnings and no errors:

- Newer Gradle 9.9.3 is available.
- Newer AGP 9.5.3 is available (the detector also identifies 9.3.3 in the same line).
- Newer Compose BOM 2026.12.00 is available; that version is incompatible with the installed API 37.0 platform because its resolved libraries require 37.1.
- Newer Kotlin and Compose plugin 2.5.0 are available.

These are update recommendations, not build failures. Versions remain pinned to the verified matrix; no warning was suppressed.

## 8. Debug APK evidence

- **Path:** `app/build/outputs/apk/debug/app-debug.apk`
- **Size:** 12,518,248 bytes
- **SHA-256:** `9b15e98732c97670d886a353a93cf526ac8c3398a9ca5b4b5d5b561220770a98`
- **Metadata:** application ID `dev.tien.sudoku`, version code 1, version name `0.1.0`, min SDK 26, target SDK 37, compile SDK 37.
- **Signature verification:** `apksigner verify --verbose` exited 0; one signer and APK Signature Scheme v2 verified.

The APK is a locally generated debug build, not a release-signed or published package.

## 9. Runtime status, blockers and risks

**Runtime launch and navigation: NOT RUN.** Host `adb devices -l` returned no connected devices. An API 37.0 AVD is installed, but its startup check raised the guest RAM from its configured 2 GiB to 4 GiB and recommended 16 GiB of host RAM; the host has 7.5 GiB total. A sandboxed launch attempt also could not access `/dev/kvm`. Host-side `emulator -accel-check` reports KVM is installed and usable, but no host-level emulator boot was attempted because the memory requirement is unsuitable for this machine. No screenshot was obtained.

The instrumentation APK did compile, so the Compose test source and runner configuration are build-verified. Actual Activity launch and navigation remain unverified until a physical device is connected or the Project Director accepts a controlled emulator run on this lower-memory host. This is the only outstanding M01 review item; build, test, APK and lint infrastructure is operational.

Other limits:

- The `sdkmanager` launcher cannot currently download its replacement CLI in this worker environment. Direct SDK metadata and actual Android compilation verified the installed packages, so package management CLI availability is not a build blocker.
- The Android SDK license file exists; this work did not accept or modify licenses.
- No screenshot, device run, connected test or production Sudoku behavior is claimed.

## 10. Files created or modified

Created during recovery:

- `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties`
- `local.properties` (ignored; contains the local SDK path)
- `app/src/main/res/drawable/ic_sudoku_app.xml`
- `app/src/main/res/values-v27/themes.xml`
- `app/src/main/res/values-night-v27/themes.xml`

Modified during recovery:

- `gradle.properties`
- `gradle/libs.versions.toml`
- `sudoku-engine/build.gradle.kts`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/res/values/themes.xml`
- `app/src/main/res/values-night/themes.xml`
- `app/src/androidTest/java/dev/tien/sudoku/ui/BasicNavigationTest.kt`
- `README.md`
- `docs/M01_REPORT.md`

Build outputs are ignored/generated artifacts, not source changes. No commit was created.

## 11. Required follow-up and recommendation

For complete device evidence, connect an authorized physical Android device with USB debugging enabled, confirm it appears under `adb devices -l`, then run:

```bash
./gradlew :app:connectedDebugAndroidTest --no-daemon --max-workers=2
```

Alternatively, the Project Director can review and accept or defer the emulator exception. No tool installation, SDK license action or source recovery work remains necessary for a reproducible M01 build. Do not begin M02 until the Project Director reviews this handoff.
