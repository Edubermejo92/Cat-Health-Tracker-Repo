#!/usr/bin/env bash
# Solo para el emulador efímero de integración continua.
set -euo pipefail
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
image="system-images;android-35;google_apis;x86_64"
sdkmanager --install emulator "$image" >/dev/null
avdmanager create avd --name cat-test --package "$image" --device pixel_6 <<<no
df -h "$HOME"
avd="${ANDROID_AVD_HOME:-${ANDROID_USER_HOME:-$HOME/.android}/avd}/cat-test.avd"
echo "disk.dataPartition.size=2048M" >> "$avd/config.ini"
adb start-server
emulator -avd cat-test -no-snapshot -no-audio -no-window -no-boot-anim -no-metrics -gpu swiftshader -memory 2048 -camera-back none >"$RUNNER_TEMP/emulator.log" 2>&1 &
emulator_pid=$!
cleanup(){
  if [[ $? != 0 ]]; then
    tail -60 "$RUNNER_TEMP/emulator.log"
    adb devices
    timeout 5 adb logcat -d -t 45 AndroidRuntime:E Capacitor/Console:E Ads:W '*:S' || true
  fi
  kill "$emulator_pid" 2>/dev/null || true
}
trap cleanup EXIT
for attempt in {1..120}; do
  kill -0 "$emulator_pid" || exit 1
  if [[ "$(timeout 5 adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == 1 ]]; then break; fi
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
