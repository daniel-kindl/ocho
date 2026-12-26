#!/usr/bin/env bash
# Runs the device tests of the GitHub debug app on the connected phone, and keeps the app
# and its data there. `connectedGithubDebugAndroidTest` removes both.
#
#   tools/device-test.sh                       all tests
#   tools/device-test.sh WorkoutJourneyTest    one class
#   tools/device-test.sh WorkoutJourneyTest#customWorkout_runsEachPhaseOnTimeAndEnds
#
# Set ANDROID_SERIAL when more than one device is connected.
set -euo pipefail

cd "$(dirname "$0")/.."
filter="${1:-}"
app=dev.danielkindl.ocho.debug
apk=app/build/outputs/apk
log=app/build/device-test.log

adb get-state > /dev/null

arguments=()
if [[ -n "$filter" ]]; then
    file=$(find app/src/androidTest -name "${filter%%#*}.kt")
    [[ -n "$file" ]] || { echo "No device test class ${filter%%#*}" >&2; exit 2; }
    package=$(sed -n 's/^package //p' "$file")
    arguments=(-e class "$package.$filter")
fi

if [[ -z "${SKIP_BUILD:-}" ]]; then
    ./gradlew --console=plain -q assembleGithubDebug assembleGithubDebugAndroidTest
fi
adb install -r "$apk/github/debug/app-github-debug.apk" > /dev/null
adb install -r "$apk/androidTest/github/debug/app-github-debug-androidTest.apk" > /dev/null
adb shell input keyevent WAKEUP

adb logcat -c
timeout 300 adb shell am instrument -w "${arguments[@]}" \
    "$app.test/androidx.test.runner.AndroidJUnitRunner" 2>&1 | tee "$log" | grep -vE '^\s+at (android|androidx|java|kotlin|org\.junit)' || true
adb logcat -d > "${log%.log}.logcat"

# `am instrument` reports success also when a test fails.
grep -qE '^OK \([1-9][0-9]* test' "$log" || { echo "Failed. Logs: $log and ${log%.log}.logcat" >&2; exit 1; }
