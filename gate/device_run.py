#!/usr/bin/env python3
"""gate/device_run.py - LEAD-OWNED. Runs on a CI emulator (adb on PATH, one device). Never run against a personal phone:
it changes the screen size, density and font scale (and restores them at the end).

  control  --apk X                      install the negative-control app, open each control screen at font 1.0 / 2.0
  app      --apk X --package P --component P/C
                                        install the app under test, open its launch screen at font 1.0 / 2.0

For every screen and scale it saves: probe JSON (work/probe/), uiautomator dump (work/dumps/), screenshot (work/evidence/),
then calls gate/probe_check.py and gate/dump_check.py, which write the status files that gate/verdict.py reads.
"""
import argparse
import json
import os
import subprocess
import sys
import time

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))  # -I removes the script dir from sys.path
import common
import dump_check

ROOT = common.ROOT
PROBE_DIR = os.path.join(ROOT, "work", "probe")
DUMP_DIR = os.path.join(ROOT, "work", "dumps")
EVID_DIR = os.path.join(ROOT, "work", "evidence")
DEV = common.CFG["device"]
SCALES = DEV["font_scales"]
PY = [sys.executable, "-I"]


def adb(*args, binary=False, timeout=60, check=False):
    r = subprocess.run(["adb", *args], stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=timeout)
    if check and r.returncode != 0:
        common.broken(f"adb {' '.join(args)} failed: {r.stderr.decode(errors='replace')[:200]}")
    return r.stdout if binary else r.stdout.decode("utf-8", errors="replace")


def sh(cmd, timeout=60):
    return adb("shell", cmd, timeout=timeout)


def prepare(apk):
    adb("wait-for-device", timeout=180)
    for _ in range(60):
        if sh("getprop sys.boot_completed").strip() == "1":
            break
        time.sleep(2)
    sh("wm size " + DEV["size"])
    sh("wm density " + str(DEV["density"]))
    sh("settings put global hidden_api_policy 1")  # lets the probe list dialog windows; debug emulator only
    sh("input keyevent 82")
    out = adb("install", "-r", "-t", apk, timeout=240)
    if "Success" not in out:
        common.broken("install failed: " + out[:200])
    for d in (PROBE_DIR, DUMP_DIR, EVID_DIR):
        os.makedirs(d, exist_ok=True)


def restore():
    sh("settings put system font_scale 1.0")
    sh("wm size reset")
    sh("wm density reset")


def open_screen(pkg, component, scale, tag):
    """Start the screen, ask the probe, save dump + screenshot. Returns the probe summary text."""
    sh(f"settings put system font_scale {scale}")
    sh(f"am force-stop {pkg}")
    sh("logcat -c")
    sh(f"am start -W -n {component}", timeout=90)
    time.sleep(4)
    summary = ""
    for _ in range(3):
        summary = sh(f"content call --uri content://{pkg}.swprobe --method scan", timeout=60)
        if "probe=ok" in summary:
            break
        time.sleep(3)
    raw = adb("exec-out", "run-as", pkg, "cat", "files/swprobe.json", binary=True)
    pj = os.path.join(PROBE_DIR, f"{tag}_{scale}.json")
    open(pj, "wb").write(raw)
    sh("uiautomator dump /sdcard/gate_dump.xml", timeout=60)
    dx = adb("exec-out", "cat", "/sdcard/gate_dump.xml", binary=True)
    open(os.path.join(DUMP_DIR, f"{tag}_{scale}.xml"), "wb").write(dx)
    open(os.path.join(EVID_DIR, f"{tag}_{scale}.png"), "wb").write(adb("exec-out", "screencap", "-p", binary=True))
    return summary.strip()


def run(cmd):
    r = subprocess.run(cmd, cwd=ROOT)
    return r.returncode


def wired(name, summary, probe_json_path, need_texts):
    ok = "probe=ok" in summary
    detail = summary[:160] or "no answer from the probe provider"
    if ok and need_texts:
        try:
            n = len(json.load(open(probe_json_path, encoding="utf-8"))["texts"])
        except Exception as e:
            ok, detail = False, f"probe answered but its file could not be read: {e}"
        else:
            if n == 0:
                ok, detail = False, "probe answered but saw no text on a real screen"
            else:
                detail = f"{detail} ({n} texts)"
    common.record(name, ok, detail)


def control(apk):
    pkg = "org.scanwhirl.gatecontrol"
    prepare(apk)
    try:
        s = open_screen(pkg, f"{pkg}/.ControlMainActivity", "1.0", "ctl_main")
        wired("ctl-probe-wired", s, os.path.join(PROBE_DIR, "ctl_main_1.0.json"), True)
        run(PY + ["gate/probe_check.py", "control", "--json", "work/probe/ctl_main_1.0.json", "--screen", "main", "--name", "ctl-probe-main-1.0"])
        open_screen(pkg, f"{pkg}/.ControlMainActivity", "2.0", "ctl_main")
        run(PY + ["gate/probe_check.py", "control", "--json", "work/probe/ctl_main_2.0.json", "--screen", "main", "--name", "ctl-probe-main-2.0"])
        for scale in SCALES:  # the 40 dp target must be found by the dump check at both font scales
            tag = f"ctl-dump-device-{scale}"
            try:
                xml = open(os.path.join(DUMP_DIR, f"ctl_main_{scale}.xml"), encoding="utf-8").read()
                n, bad = dump_check.small_targets(xml, DEV["density"], pkg)
                descs = sorted(b["desc"] for b in bad)
                ok = descs == ["CTL-TARGET40"]
                common.record(tag, ok, f"{n} touch targets; small ones: {descs} (must be exactly the 40 dp control, and not the 56 dp one)")
            except Exception as e:
                common.record(tag, False, f"dump unreadable: {e}")
        open_screen(pkg, f"{pkg}/.ControlOffscreenActivity", "1.0", "ctl_offscreen")
        run(PY + ["gate/probe_check.py", "control", "--json", "work/probe/ctl_offscreen_1.0.json", "--screen", "offscreen", "--name", "ctl-probe-offscreen-1.0"])
        open_screen(pkg, f"{pkg}/.ControlScrollActivity", "1.0", "ctl_scroll")
        run(PY + ["gate/probe_check.py", "control", "--json", "work/probe/ctl_scroll_1.0.json", "--screen", "scroll", "--name", "ctl-probe-scroll-1.0"])
        open_screen(pkg, f"{pkg}/.ControlDialogActivity", "1.0", "ctl_dialog")
        run(PY + ["gate/probe_check.py", "control", "--json", "work/probe/ctl_dialog_1.0.json", "--screen", "dialog", "--name", "ctl-probe-dialog-1.0"])
    finally:
        restore()


def app(apk, pkg, component):
    prepare(apk)
    try:
        for scale in SCALES:
            s = open_screen(pkg, component, scale, "app_launch")
            if scale == SCALES[0]:
                wired("app-probe-wired", s, os.path.join(PROBE_DIR, f"app_launch_{scale}.json"), True)
            run(PY + ["gate/probe_check.py", "app", "--json", f"work/probe/app_launch_{scale}.json", "--name", f"app-probe-{scale}"])
            run(PY + ["gate/dump_check.py", "--dump", f"work/dumps/app_launch_{scale}.xml", "--density", str(DEV["density"]), "--package", pkg, "--name", f"app-dump-{scale}"])
    finally:
        restore()


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("mode", choices=["control", "app"])
    ap.add_argument("--apk", required=True)
    ap.add_argument("--package")
    ap.add_argument("--component")
    a = ap.parse_args()
    if a.mode == "control":
        control(a.apk)
    else:
        if not a.package or not a.component:
            common.broken("app mode needs --package and --component")
        app(a.apk, a.package, a.component)


if __name__ == "__main__":
    main()
