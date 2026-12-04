#!/usr/bin/env bash
# LEAD-OWNED (ADR-01). Runs inside the CI emulator. Installs the debug APK, opens the debug gallery at font scale 1.0 and 2.0,
# saves a screenshot, a UI dump and the app's own clip/target report. No real data involved.
set -u
apk="$1"
pkg=com.scanwhirl.app.v3test
mkdir -p evidence
adb install -r "$apk" || { echo "INSTALL_FAILED" > evidence/device_status.txt; exit 0; }
adb shell wm size    > evidence/wm.txt
adb shell wm density >> evidence/wm.txt
for scale in 1.0 2.0; do
  adb shell settings put system font_scale "$scale"
  adb shell am force-stop "$pkg"
  adb logcat -c
  adb shell am start -W -n "$pkg/org.scanwhirl.app.GalleryActivity" > "evidence/start_$scale.txt" 2>&1
  sleep 5
  adb shell uiautomator dump /sdcard/dump.xml > /dev/null 2>&1
  adb pull /sdcard/dump.xml "evidence/dump_$scale.xml" > /dev/null 2>&1
  adb exec-out screencap -p > "evidence/gallery_$scale.png"
  adb logcat -d -s SW_CLIP:I SW_TARGET:I SW_ERR:E AndroidRuntime:E > "evidence/log_$scale.txt" 2>&1
done
adb shell settings put system font_scale 1.0
echo "OK" > evidence/device_status.txt
