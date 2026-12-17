#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
APK="$ROOT/app/build/outputs/apk/debug/app-debug.apk"
PACKAGE_ID="dev.tien.sudoku"
EXPECTED_SHA="$(awk '{print $1}' "$ROOT/reports/m11/apk.sha256")"
STAMP="$(date -u +%Y%m%dT%H%M%SZ)"
EVIDENCE="$ROOT/reports/m12/device-$STAMP"

if [[ -z "${M12_DEVICE_SERIAL:-}" ]]; then
  echo "Set M12_DEVICE_SERIAL to the exact authorized device serial from adb devices -l." >&2
  exit 2
fi
if ! command -v adb >/dev/null || ! command -v sha256sum >/dev/null; then
  echo "adb and sha256sum must be available in PATH." >&2
  exit 2
fi
if [[ ! -f "$APK" ]]; then
  echo "Debug APK missing: $APK" >&2
  exit 2
fi
ACTUAL_SHA="$(sha256sum "$APK" | awk '{print $1}')"
if [[ "$ACTUAL_SHA" != "$EXPECTED_SHA" ]]; then
  echo "APK SHA-256 mismatch. Expected $EXPECTED_SHA, got $ACTUAL_SHA" >&2
  exit 2
fi

mkdir -p "$EVIDENCE"
adb devices -l | tee "$EVIDENCE/adb-devices.txt"
DEVICE_STATE="$(adb -s "$M12_DEVICE_SERIAL" get-state 2>/dev/null || true)"
if [[ "$DEVICE_STATE" != "device" ]]; then
  echo "Device $M12_DEVICE_SERIAL is not authorized and online (state: ${DEVICE_STATE:-unknown})." >&2
  exit 2
fi
mapfile -t ONLINE_SERIALS < <(adb devices | awk 'NR > 1 && $2 == "device" { print $1 }')
if [[ "${#ONLINE_SERIALS[@]}" -ne 1 || "${ONLINE_SERIALS[0]}" != "$M12_DEVICE_SERIAL" ]]; then
  echo "Connect only the selected authorized device before running connected instrumentation." >&2
  exit 2
fi

{
  echo "serial=$M12_DEVICE_SERIAL"
  echo "apk=$APK"
  echo "applicationId=$PACKAGE_ID"
  echo "sha256=$ACTUAL_SHA"
  adb -s "$M12_DEVICE_SERIAL" shell getprop ro.product.manufacturer
  adb -s "$M12_DEVICE_SERIAL" shell getprop ro.product.model
  adb -s "$M12_DEVICE_SERIAL" shell getprop ro.build.version.release
  adb -s "$M12_DEVICE_SERIAL" shell getprop ro.build.version.sdk
  adb -s "$M12_DEVICE_SERIAL" shell wm size
  adb -s "$M12_DEVICE_SERIAL" shell wm density
  adb -s "$M12_DEVICE_SERIAL" shell settings get system font_scale
} | tee "$EVIDENCE/device-info.txt"

EXISTING_PACKAGE="$(adb -s "$M12_DEVICE_SERIAL" shell pm path "$PACKAGE_ID" 2>/dev/null || true)"
if [[ -n "$EXISTING_PACKAGE" && "${M12_ALLOW_UPDATE:-}" != "YES" ]]; then
  echo "The app already exists on this device. Use a dedicated test profile/device, or explicitly set M12_ALLOW_UPDATE=YES after confirming its local data may be updated." >&2
  echo "No app data was cleared or changed." >&2
  exit 2
fi

adb -s "$M12_DEVICE_SERIAL" install -r "$APK" | tee "$EVIDENCE/install.txt"
adb -s "$M12_DEVICE_SERIAL" shell monkey -p "$PACKAGE_ID" 1 | tee "$EVIDENCE/launch.txt"
adb -s "$M12_DEVICE_SERIAL" exec-out screencap -p > "$EVIDENCE/home-launch.png"

cd "$ROOT"
set +e
./gradlew :app:connectedDebugAndroidTest --no-daemon --max-workers=2 2>&1 | tee "$EVIDENCE/connected-instrumentation.txt"
TEST_STATUS=${PIPESTATUS[0]}
set -e
echo "$TEST_STATUS" > "$EVIDENCE/connected-instrumentation.exit-code"

adb -s "$M12_DEVICE_SERIAL" logcat -d -v threadtime | grep -E 'dev\.tien\.sudoku|AndroidRuntime|FATAL EXCEPTION|ANR in' > "$EVIDENCE/application-logcat.txt" || true
for RESULT_DIR in \
  "$ROOT/app/build/reports/androidTests/connected/debug" \
  "$ROOT/app/build/outputs/androidTest-results/connected/debug"; do
  if [[ -d "$RESULT_DIR" ]]; then
    mkdir -p "$EVIDENCE/$(basename "$(dirname "$RESULT_DIR")")-$(basename "$RESULT_DIR")"
    cp -a "$RESULT_DIR/." "$EVIDENCE/$(basename "$(dirname "$RESULT_DIR")")-$(basename "$RESULT_DIR")/"
  fi
done

echo "Evidence directory: $EVIDENCE"
echo "Instrumentation exit code: $TEST_STATUS"
echo "The launch screenshot is genuine. Capture each remaining screen manually using the commands in docs/M12_DEVICE_RUNBOOK.md."
exit "$TEST_STATUS"
