#!/usr/bin/env bash
# Solo para el emulador efímero de integración continua.
set -euo pipefail
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
image="system-images;android-35;google_apis;x86_64"
sdkmanager --install emulator "$image" >/dev/null
avdmanager create avd --name cat-test --package "$image" --device pixel_6 <<<no
emulator -avd cat-test -no-snapshot -no-audio -no-window -no-boot-anim -gpu swiftshader_indirect -camera-back none >"$RUNNER_TEMP/emulator.log" 2>&1 &
emulator_pid=$!
trap 'kill "$emulator_pid" 2>/dev/null || true' EXIT
timeout 90 adb wait-for-device
for attempt in {1..120}; do
  if [[ "$(adb shell getprop sys.boot_completed | tr -d '\r')" == 1 ]]; then break; fi
  sleep 2
done
adb shell input keyevent 82
adb install android/app/build/outputs/apk/debug/app-debug.apk
adb shell am start -W -n com.ebldigital.cathealthtracker/.MainActivity
mkdir -p captures
sleep 6
adb exec-out screencap -p > captures/welcome.png
pid=$(adb shell pidof com.ebldigital.cathealthtracker | tr -d '\r')
adb forward tcp:9222 localabstract:webview_devtools_remote_"$pid"
node smoke.mjs
adb exec-out screencap -p > captures/home.png
adb forward --remove tcp:9222
