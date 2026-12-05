#!/usr/bin/env python3
"""tools/phone_run.py - LEAD-OWNED. Takes the milestone review frames on the OWNER'S PHONE by driving the test app with adb
(the same chains of taps that gate/screens.json uses on the emulator), so the owner does not have to open every screen by hand.

Only run it when the owner has said yes in that message. It asks for --owner-ok to remind whoever runs it.

What it touches on the phone, and puts back at the end (also when it fails half way):
  - installs/replaces ONE app: the test APK (package com.scanwhirl.app.v3test, debug-signed, side by side with the real app); never the real app
  - clears that test app's own data before every chain (fictional PDFs only; nothing of the owner's)
  - the system font size (1.0 and 2.0 are set, the original value is put back)
  - the status bar demo mode (clock 10:00, full battery), switched off at the end
  - "stay awake while charging" (so the screen does not lock half way through), set back to its old value at the end
  - a temporary folder /data/local/tmp/sw_seed (fictional PDFs), deleted at the end
It never changes screen size or density, never touches Play, never opens another app, and refuses any phone that is not
1080x2460 at 480 dpi (Infinix X6711).

  python tools/phone_run.py --milestone M1 --apk <file.apk> --owner-ok [--modes dark,light] [--scales 1.0,2.0] [--dry]
Output: work/session-<M>/frames/<mode>_f<scale>_<screen>.png (1080x2460), SESSION.json, and tiles in work/session-<M>/tiles/
"""
import argparse
import datetime
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import time

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SDK = os.path.join(os.environ.get("LOCALAPPDATA", ""), "Android", "Sdk", "platform-tools")
if os.path.isdir(SDK):
    os.environ["PATH"] = SDK + os.pathsep + os.environ.get("PATH", "")
sys.path.insert(0, os.path.join(ROOT, "gate"))
import device_run as dr  # the emulator harness: tap-by-text steps, seeding, starting through the launcher alias
import common

PKG = "com.scanwhirl.app.v3test"
PHONE = dict(model="X6711", size="1080x2460", density=480)
DEMO = "com.android.systemui.demo"


def sh(cmd, timeout=60):
    return dr.sh(cmd, timeout=timeout)


def check_phone():
    out = dr.adb("devices")
    devs = [l.split("\t")[0] for l in out.splitlines()[1:] if l.strip().endswith("device")]
    if len(devs) != 1:
        sys.exit(f"STOP: exactly one phone must be connected over adb (found {len(devs)}).")
    model = sh("getprop ro.product.model").strip()
    size = dr.effective(sh("wm size"))
    dens = dr.effective(sh("wm density"))
    if PHONE["model"] not in model or size != PHONE["size"] or str(dens) != str(PHONE["density"]):
        sys.exit(f"STOP: this is not the owner's phone (model '{model}', {size} at {dens} dpi). Nothing was changed.")
    return dict(serial=devs[0], model=model, android=sh("getprop ro.build.version.release").strip(), sdk=sh("getprop ro.build.version.sdk").strip(),
                size=size, density=dens, font_scale=sh("settings get system font_scale").strip())


def apk_package(apk):
    """Package name of the APK, read without installing (aapt is not needed: the zip's manifest is binary, so ask the build info next to it)."""
    info = os.path.join(os.path.dirname(apk), "BUILD_INFO.txt")
    text = open(info, encoding="utf-8").read() if os.path.exists(info) else ""
    m = re.search(r"package:.*?name='([^']+)'", text)
    return m.group(1) if m else None


def demo_on():
    sh("settings put global sysui_demo_allowed 1")
    for a in ("-e command enter", "-e command clock -e hhmm 1000", "-e command battery -e level 100 -e plugged false",
              "-e command network -e wifi show -e level 4 -e fully true", "-e command network -e mobile show -e datatype none -e level 4 -e fully true",
              "-e command notifications -e visible false"):
        sh(f"am broadcast -a {DEMO} {a}")


def demo_off():
    sh(f"am broadcast -a {DEMO} -e command exit")


def seed_mode(mode):
    """The app reads its look from its own preferences: 'dark' or 'light'."""
    local = os.path.join(ROOT, "work", "phone_prefs.xml")
    os.makedirs(os.path.dirname(local), exist_ok=True)
    with open(local, "w", encoding="utf-8") as fh:
        fh.write(f"<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n    <string name=\"mode\">{mode}</string>\n</map>\n")
    dr.adb("push", local, "/data/local/tmp/sw_prefs.xml", timeout=60, check=True)
    sh(f"run-as {PKG} sh -c 'mkdir -p shared_prefs; cat /data/local/tmp/sw_prefs.xml > shared_prefs/scanwhirl_ui.xml'")


def frame(path):
    png = dr.adb("exec-out", "screencap", "-p", binary=True, timeout=90)
    if dr.png_size(png) != [1080, 2460]:
        raise RuntimeError(f"screenshot is {dr.png_size(png)}, expected [1080, 2460]")
    with open(path, "wb") as fh:
        fh.write(png)


def run_chain(chain, mode, scale, sets, frames_dir, log):
    started = False
    for attempt in (1, 2):
        sh("input keyevent 3")
        sh(f"am force-stop {PKG}")
        sh(f"pm clear {PKG}")
        dr.seed_library(PKG, sets, chain["seed"])
        seed_mode(mode)
        demo_on()  # the status bar slipped back to the real clock after a few apps starts: set it again before every chain
        started = dr.start_app(PKG, f"{PKG}/{chain['activity']}")
        if started:
            break
    if not started:
        log.append(dict(chain=chain["id"], mode=mode, scale=scale, ok=False, why="the app did not come to the front"))
        return
    failed = None
    for scr in chain["screens"]:
        sid = scr["id"]
        name = f"{mode}_f{scale.replace('.', '')}_{sid}"
        if failed:
            log.append(dict(frame=name, ok=False, why=f"not reached: '{failed}' failed before it"))
            continue
        try:
            for step in scr["steps"]:
                dr.do_step(step)
            time.sleep(2.5)
            demo_on()
            time.sleep(1)
            frame(os.path.join(frames_dir, name + ".png"))
            log.append(dict(frame=name, ok=True, title=scr.get("title", "")))
        except Exception as e:
            failed = sid
            log.append(dict(frame=name, ok=False, why=str(e)[:200]))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--milestone", required=True)
    ap.add_argument("--apk", required=True)
    ap.add_argument("--owner-ok", action="store_true", help="the owner said yes in this very message")
    ap.add_argument("--modes", default="dark,light")
    ap.add_argument("--scales", default="1.0,2.0")
    ap.add_argument("--chains", default="", help="only these chains, comma separated (a quick test of one screen)")
    ap.add_argument("--dry", action="store_true", help="only check the phone and list what would be done")
    a = ap.parse_args()
    if not a.owner_ok:
        sys.exit("STOP: run this only when the owner has said yes in that message (add --owner-ok).")
    modes, scales = a.modes.split(","), a.scales.split(",")
    from screens_check import screens
    chains = [c for c in screens()["app"]["chains"] if "gallery" not in c["id"] and c["id"] != "chain_dark"]
    if a.chains:
        want = set(a.chains.split(","))
        chains = [c for c in chains if c["id"] in want]
    info = check_phone()
    plan = f"{len(chains)} chains x {len(modes)} looks x {len(scales)} font sizes"
    print("phone OK:", info)
    print("plan:", plan)
    if a.dry:
        return
    pkg = apk_package(a.apk)
    if pkg != PKG:
        sys.exit(f"STOP: the APK's package must be {PKG} (BUILD_INFO.txt says {pkg}). The real app is never touched.")
    out = os.path.join(ROOT, "work", f"session-{a.milestone}")
    frames_dir = os.path.join(out, "frames")
    shutil.rmtree(out, ignore_errors=True)
    os.makedirs(frames_dir)
    sha = hashlib.sha256(open(a.apk, "rb").read()).hexdigest()
    log = []
    original_font = info["font_scale"]
    original_stay = sh("settings get global stay_on_while_plugged_in").strip()
    started = datetime.datetime.now().isoformat(timespec="seconds")
    try:
        def install(*flags):
            q = subprocess.run(["adb", "install", *flags, a.apk], stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=300)
            return q.stdout.decode("utf-8", errors="replace")
        r = install("-r", "-t")
        if "INSTALL_FAILED_UPDATE_INCOMPATIBLE" in r:  # every CI build has its own debug key: remove ONLY the test package (fictional files) and install again
            assert PKG == "com.scanwhirl.app.v3test"
            subprocess.run(["adb", "uninstall", PKG], stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=120)
            r = install("-t")
        if "Success" not in r:
            sys.exit("STOP: install failed: " + r[:400])
        sets = dr.push_seeds(PKG)
        sh("settings put global stay_on_while_plugged_in 7")
        sh("input keyevent 224")  # wake
        demo_on()
        for scale in scales:
            sh(f"settings put system font_scale {scale}")
            time.sleep(2)
            for mode in modes:
                for chain in chains:
                    run_chain(chain, mode, scale, sets, frames_dir, log)
                    print(f"  {mode} {scale} {chain['id']}: {sum(1 for x in log if x.get('ok'))} frames so far", flush=True)
    finally:
        sh(f"settings put system font_scale {original_font if original_font not in ('null', '') else '1.0'}")
        demo_off()
        sh(f"settings put global stay_on_while_plugged_in {original_stay if original_stay.isdigit() else '0'}")
        sh("rm -rf /data/local/tmp/sw_seed /data/local/tmp/sw_prefs.xml")
        sh("input keyevent 3")
    ok = [x for x in log if x.get("ok")]
    bad = [x for x in log if not x.get("ok")]
    with open(os.path.join(out, "SESSION.json"), "w", encoding="utf-8") as fh:
        json.dump(dict(milestone=a.milestone, started=started, finished=datetime.datetime.now().isoformat(timespec="seconds"), device=info,
                       apk=os.path.basename(a.apk), apk_sha256=sha, package=PKG, modes=modes, scales=scales, frames_ok=len(ok), frames_failed=len(bad),
                       failed=bad, restored=dict(font_scale=original_font, demo_status_bar="off", stay_on_while_plugged_in=original_stay), method="driven by tools/phone_run.py with adb"), fh, indent=1)
    print(f"done: {len(ok)} frames, {len(bad)} failed; font size and status bar put back. See {out}")
    for b in bad[:10]:
        print("  FAILED:", b)


if __name__ == "__main__":
    main()
