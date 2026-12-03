#!/usr/bin/env bash
set -euo pipefail
pk=com.scanwhirl.app.v3test
mkdir -p evidence
fixture=$(mktemp --suffix=.pdf)
bash tools/check-pdf.sh "$fixture"
trap 'rm -f "$fixture"; adb logcat -d -t 1200 >evidence/logcat.txt || true' EXIT
adb install -r "$1"
adb shell pm clear "$pk"
adb shell am start -W "$pk/org.scanwhirl.app.MainActivity"
dump() { adb shell uiautomator dump /sdcard/sw-window.xml >/dev/null; adb pull /sdcard/sw-window.xml evidence/window.xml >/dev/null; }
locate() {
  python3 - "$1" <<'PY'
import re,sys,xml.etree.ElementTree as E
label=sys.argv[1]
for n in E.parse('evidence/window.xml').iter('node'):
    if label in (n.get('text'),n.get('content-desc')):
        x,y,a,b=map(int,re.findall(r'\d+',n.get('bounds'))); print((x+a)//2,(y+b)//2); break
else:
    raise SystemExit("Not visible: "+label)
PY
}
require() {
  for try in {1..7}; do dump; if result=$(locate "$1" 2>/dev/null); then echo "$result"; return; fi; sleep 1; done
  locate "$1"
}
tap() { local xy; xy=$(require "$1"); adb shell input tap $xy; }
ss() { adb exec-out screencap -p >"evidence/$1.png"; }
require 'Start with a scan' >/dev/null
ss 01-empty-light
adb shell mkdir -p /sdcard/Download
adb push "$fixture" /sdcard/Download/Practice.pdf
adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Download/Practice.pdf >/dev/null || true
tap 'Import PDF'
dump
if ! locate 'Practice.pdf' >/dev/null 2>&1; then
  if locate 'Show roots' >/dev/null 2>&1; then
    tap 'Show roots'
    tap Downloads
  fi
fi
tap 'Practice.pdf'
require 'Share PDF' >/dev/null
before=$(sha256sum "$fixture" | cut -d' ' -f1)
imported=$(adb shell run-as "$pk" sha256sum files/documents/Practice.pdf | tr -d '\r' | cut -d' ' -f1)
test "$imported" = "$before"
ss 09-imported
tap 'Save a copy'
tap 'Save'
require 'Share PDF' >/dev/null
copied=$(adb shell 'find /sdcard/Download /sdcard/Documents -maxdepth 2 -type f -name "*.pdf" 2>/dev/null || true' | tr -d '\r' | grep -v -x '/sdcard/Download/Practice.pdf' | head -1 || true)
test -n "$copied"
saved=$(adb shell "sha256sum \"$copied\"" | tr -d '\r' | cut -d' ' -f1)
test "$saved" = "$before"
tap 'Back'
require Practice >/dev/null
ss 02-library
tap Tools
require 'Compress a PDF' >/dev/null
ss 03-tools
tap 'Compress a PDF'
tap Practice
tap 'Target size in kilobytes'
adb shell input text 1
adb shell input keyevent 4
tap 'Find a smaller copy'
require 'Not saved yet' >/dev/null
test "$(adb shell run-as "$pk" ls files/documents | tr -d '\r' | wc -l)" -eq 1
ss 04-missed-target
tap 'Keep this copy'
require 'Saved to Library' >/dev/null
test "$(adb shell run-as "$pk" ls files/documents | tr -d '\r' | wc -l)" -eq 2
test "$(adb shell run-as "$pk" sha256sum files/documents/Practice.pdf | tr -d '\r' | cut -d' ' -f1)" = "$before"
ss 05-kept-copy
tap 'Open PDF'
require 'Share PDF' >/dev/null
tap 'Switch to dark theme'
ss 06-dark-viewer
adb shell settings put system accelerometer_rotation 0
adb shell settings put system user_rotation 1
sleep 3
ss 07-landscape
python3 - <<'PY'
import struct
with open('evidence/07-landscape.png','rb') as f:
    f.seek(16)
    w,h=struct.unpack('>II',f.read(8))
assert w>h,(w,h)
PY
adb shell settings put system user_rotation 0
adb shell settings put system font_scale 2.0
sleep 3
ss 08-large-text
echo 'Device passed: real import and export (matching bytes), library, tools, target miss preserves originals, keep copy, open copy, theme, rotation.'
