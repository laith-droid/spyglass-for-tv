#!/usr/bin/env bash
# Inside the container: starts the emulator, installs the app and walks through it with the remote's keys.
set -uo pipefail
image='system-images;android-34;android-tv;x86'
mkdir -p "$ANDROID_AVD_HOME"
if [ ! -d /w/sdk/system-images ]; then
  cp -r /opt/android-sdk-linux/{licenses,cmdline-tools,platform-tools} /w/sdk/
fi
PATH=$(ls -d /w/sdk/cmdline-tools/*/bin | tail -1):/w/sdk/platform-tools:/w/sdk/emulator:$PATH
# Never answers a licence question: if this asks one, a person has to read it first.
[ -x /w/sdk/emulator/emulator ] || sdkmanager --sdk_root=/w/sdk --install emulator "$image" < /dev/null > /w/sdk.log || { tail /w/sdk.log; exit 1; }
echo no | avdmanager create avd --force -n tv -k "$image" -d tv_1080p > /dev/null || exit 1
adb start-server 2> /dev/null # makes the key first: the emulator only trusts one it finds when it starts
emulator -avd tv -no-metrics -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 3072 -cores 4 > /w/emulator.log 2>&1 &
timeout 200 adb wait-for-device || { adb devices; tail -30 /w/emulator.log; exit 1; }
timeout 300 sh -c 'until [ "$(adb shell getprop sys.boot_completed | tr -d "\r")" = 1 ]; do sleep 3; done' || { tail -30 /w/emulator.log; exit 1; }
echo "Android TV started after $SECONDS s"
for scale in window_animation_scale transition_animation_scale animator_duration_scale; do adb shell settings put global $scale 0; done
out=/src/app/build/outputs/apk
if [ -f /w/old.apk ]; then
  adb install -r /w/old.apk > /dev/null && adb shell am start -W -n net.spyglass.tv/.MainActivity > /dev/null; sleep 5
  if adb install -r $out/release/app-release.apk; then echo "update over the older app: ok, now $(adb shell dumpsys package net.spyglass.tv | grep -m1 versionName | tr -d ' \r')"; else echo "UPDATE FAILED"; exit 1; fi
  adb uninstall net.spyglass.tv > /dev/null
fi
# The private build saves its address; the public build over it opens Spyglass without asking. The control: a public
# build on a TV that has no address does ask.
opens() { # installs $1 over what is there and prints the screen it ends on: MainActivity or AddressActivity
  adb install -r "$1" > /dev/null || return 1
  adb shell am start -W -n net.spyglass.tv/.MainActivity > /dev/null; sleep 6
  adb shell dumpsys activity activities | grep -m1 topResumedActivity | grep -oE 'MainActivity|AddressActivity'
}
[ "$(opens $out/release/app-release.apk)" = AddressActivity ] || { echo "A PUBLIC BUILD DID NOT ASK"; exit 1; }
adb uninstall net.spyglass.tv > /dev/null
[ "$(opens /w/private.apk)" = MainActivity ] || { echo "THE PRIVATE BUILD DID NOT OPEN SPYGLASS"; exit 1; }
[ "$(opens $out/release/app-release.apk)" = MainActivity ] || { echo "THE PUBLIC APP LOST THE ADDRESS"; exit 1; }
echo "public app over the private one: ok, no address asked"
adb uninstall net.spyglass.tv > /dev/null
adb install -r $out/debug/app-debug.apk > /dev/null && adb install -r $out/androidTest/debug/app-debug-androidTest.apk > /dev/null || exit 1
adb logcat -c
timeout 500 adb shell am instrument -w -e server 10.0.2.2:5173 net.spyglass.tv.test/androidx.test.runner.AndroidJUnitRunner | grep -v s_gl | tee /w/shots/result.txt
adb pull -q /sdcard/Android/data/net.spyglass.tv/files/shots/. /w/shots/ 2>&1 | tail -1
adb logcat -d > /w/shots/logcat.txt
adb emu kill > /dev/null 2>&1
if grep -q '^OK (' /w/shots/result.txt; then echo "remote-control test: PASSED"; else echo "remote-control test: NOT PASSED"; exit 1; fi
