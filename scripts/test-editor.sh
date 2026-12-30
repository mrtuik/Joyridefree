#!/bin/sh
# Run on a fresh, unlocked Android 12+ emulator. No ChatGPT login or screen sharing.
# Android 12 tests node editing. Android 13+ also reproduces virtual editor input (#64).
# On Apple Silicon, create one with the SDK tools and boot it first:
#   sdkmanager 'system-images;android-31;default;arm64-v8a'
#   avdmanager create avd -n Joyride12 -k 'system-images;android-31;default;arm64-v8a' -d pixel_5
#   emulator -avd Joyride12 -no-snapshot
# Then use the serial from "adb devices", e.g. ANDROID_SERIAL=emulator-5554 ./scripts/test-editor.sh
set -eu
cd "$(dirname "$0")/.."
: "${ANDROID_SERIAL:?Select the test emulator with ANDROID_SERIAL}"
device() { adb -s "$ANDROID_SERIAL" "$@"; }
case "$ANDROID_SERIAL" in
    emulator-*) ;;
    *) echo 'Use a fresh test emulator.' >&2; exit 1 ;;
esac
[ "$(device shell getprop ro.kernel.qemu)" = 1 ]
[ "$(device shell getprop ro.build.version.sdk)" -ge 31 ] || {
    echo 'Expected an Android 12 or newer emulator.' >&2
    exit 1
}
[ "$(device shell getprop sys.boot_completed)" = 1 ]
./gradlew assembleDebug assembleDebugAndroidTest
device install -r -t app/build/outputs/apk/debug/app-debug.apk
device install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
result=$(device shell am instrument -w -e legacyEditor true \
    -e class inc.fun.joyride.skydive.LegacyEditorTest \
    inc.fun.joyride.debug.test/androidx.test.runner.AndroidJUnitRunner)
printf '%s\n' "$result"
printf '%s\n' "$result" | grep -q '^OK (1 test)'
