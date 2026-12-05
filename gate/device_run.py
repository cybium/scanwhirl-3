#!/usr/bin/env python3
"""gate/device_run.py - LEAD-OWNED. Runs on a CI emulator (adb on PATH, one device). Never run against a personal phone:
it changes the screen size, density and font scale, clears the app's data, and restores size/density/font at the end.

  control  --apk X                      install the negative-control app, open each control screen at font 1.0 / 2.0
  app      --apk X --package P          install the app under test and open EVERY screen and dialog listed in gate/screens.json
                                        at font 1.0 and 2.0 (chains of taps, fictional PDF files seeded into the library)

First it records what the emulator really is (wm size, wm density, Android API, size of a real screenshot) in work/probe/device.json
and gate/device_check.py compares that with gate/config.json "device" (the owner's phone). Different = FAIL.
For every screen and scale it saves: probe JSON (work/probe/), uiautomator dump (work/dumps/), screenshot (work/evidence/),
then gate/probe_check.py, gate/dump_check.py and gate/screens_check.py write the status files that gate/verdict.py reads.
"""
import argparse
import json
import os
import re
import shutil
import struct
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))  # -I removes the script dir from sys.path
import common
import seed_pdfs

ROOT = common.ROOT
PROBE_DIR = os.path.join(ROOT, "work", "probe")
DUMP_DIR = os.path.join(ROOT, "work", "dumps")
EVID_DIR = os.path.join(ROOT, "work", "evidence")
OPEN_DIR = os.path.join(ROOT, "work", "screens")
DEV = common.CFG["device"]
SCALES = DEV["font_scales"]
PY = [sys.executable, "-I"]
W, H = (int(x) for x in DEV["size"].split("x"))
BOUNDS = re.compile(r"\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]")


class StepError(Exception):
    pass


def adb(*args, binary=False, timeout=60, check=False):
    try:
        r = subprocess.run(["adb", *args], stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=timeout)
    except subprocess.TimeoutExpired:  # a stuck emulator command must not end the whole run: the screen that needed it is reported as failed
        shown = " ".join(args)[:80]
        print(f"WARNING: adb {shown} timed out after {timeout} s", flush=True)
        return b"" if binary else ""
    if check and r.returncode != 0:
        common.broken(f"adb {' '.join(args)} failed: {r.stderr.decode(errors='replace')[:200]}")
    return r.stdout if binary else r.stdout.decode("utf-8", errors="replace")


def sh(cmd, timeout=60):
    return adb("shell", cmd, timeout=timeout)


def run(cmd):
    return subprocess.run(cmd, cwd=ROOT).returncode


def png_size(png):
    if len(png) < 24 or png[:8] != b"\x89PNG\r\n\x1a\n":
        return None
    w, h = struct.unpack(">II", png[16:24])
    return [w, h]


def effective(raw):
    from device_check import effective as eff
    return eff(raw)


def record_device(name):
    """What is this emulator, really? Written to work/probe/device.json and judged by gate/device_check.py."""
    time.sleep(3)
    raw_size, raw_dens = sh("wm size"), sh("wm density")
    d = dict(size=effective(raw_size), density=effective(raw_dens), wm_size_raw=raw_size.strip(), wm_density_raw=raw_dens.strip(),
             api=int(sh("getprop ro.build.version.sdk").strip() or 0), release=sh("getprop ro.build.version.release").strip(),
             model=sh("getprop ro.product.model").strip(), abi=sh("getprop ro.product.cpu.abi").strip(),
             screenshot=png_size(adb("exec-out", "screencap", "-p", binary=True)))
    try:
        d["density"] = int(d["density"])
    except ValueError:
        pass
    os.makedirs(PROBE_DIR, exist_ok=True)
    with open(os.path.join(PROBE_DIR, "device.json"), "w", encoding="utf-8") as fh:
        json.dump(d, fh, indent=1)
    run(PY + ["gate/device_check.py", "check", "--file", "work/probe/device.json", "--name", name])


def prepare(apk, device_check_name):
    adb("wait-for-device", timeout=180)
    for _ in range(60):
        if sh("getprop sys.boot_completed").strip() == "1":
            break
        time.sleep(2)
    sh("wm size " + DEV["size"])
    sh("wm density " + str(DEV["density"]))
    sh("settings put global hidden_api_policy 1")  # lets the probe list dialog windows; debug emulator only
    sh("input keyevent 82")
    record_device(device_check_name)
    out = adb("install", "-r", "-t", apk, timeout=240)
    if "Success" not in out:
        common.broken("install failed: " + out[:200])
    for d in (PROBE_DIR, DUMP_DIR, EVID_DIR, OPEN_DIR):
        os.makedirs(d, exist_ok=True)


def restore():
    sh("settings put system font_scale 1.0")
    sh("wm size reset")
    sh("wm density reset")


# ---------------------------------------------------------------- looking at the screen and tapping by text
def ui_nodes():
    xml = ""
    for _ in range(4):
        sh("uiautomator dump /sdcard/gate_ui.xml", timeout=60)
        xml = adb("exec-out", "cat", "/sdcard/gate_ui.xml", binary=True).decode("utf-8", errors="replace")
        if "<hierarchy" in xml:
            break
        time.sleep(2)
    nodes = []
    try:
        root = ET.fromstring(xml)
    except ET.ParseError:
        return nodes
    for el in root.iter("node"):
        m = BOUNDS.match(el.get("bounds", ""))
        if not m:
            continue
        l, t, r, b = map(int, m.groups())
        if r - l <= 0 or b - t <= 0 or r <= 0 or b <= 0 or l >= W or t >= H:
            continue
        nodes.append(dict(text=el.get("text", "") or "", desc=el.get("content-desc", "") or "", clickable=el.get("clickable") == "true",
                          cx=(max(l, 0) + min(r, W)) // 2, cy=(max(t, 0) + min(b, H)) // 2))
    return nodes


def find(label, nodes):
    want = label.casefold()
    for test in (lambda s: s == want, lambda s: s.startswith(want), lambda s: want in s):
        for only_clickable in (True, False):
            for n in nodes:
                if only_clickable and not n["clickable"]:
                    continue
                if any(test(s.casefold()) for s in (n["text"], n["desc"]) if s):
                    return n
    return None


def do_step(step):
    if "tap" in step:
        for attempt in range(7):
            n = find(step["tap"], ui_nodes())
            if n:
                sh(f"input tap {n['cx']} {n['cy']}")
                time.sleep(1.5)
                return
            if attempt < 6:
                sh(f"input swipe {W // 2} {H * 2 // 3} {W // 2} {H // 4} 400")  # the thing may be below the fold
                time.sleep(1)
        raise StepError(f"could not find '{step['tap']}' on screen (after scrolling)")
    if "type" in step:
        sh("input text '" + step["type"].replace(" ", "%s").replace("'", "") + "'")
        time.sleep(1)
        return
    if "wait" in step:
        end = time.time() + step.get("timeout", 60)
        polls = 0
        while time.time() < end:
            if find(step["wait"], ui_nodes()):
                time.sleep(1)
                return
            polls += 1
            if polls % 2 == 0:  # what we wait for may be below the fold (large font)
                sh(f"input swipe {W // 2} {H * 3 // 5} {W // 2} {H // 4} 400")
            time.sleep(2)
        raise StepError(f"'{step['wait']}' never appeared")
    if "sleep" in step:
        time.sleep(step["sleep"])
        return
    if "scroll" in step:  # n > 0 scrolls down n pages, n < 0 scrolls back up (one page = a long swipe of about 500 dp)
        n = int(step["scroll"])
        for _ in range(abs(n)):
            a, b = (H * 5 // 6, H // 5) if n > 0 else (H // 5, H * 5 // 6)
            sh(f"input swipe {W // 2} {a} {W // 2} {b} 600")
            time.sleep(1)
        time.sleep(1)
        return
    if step.get("back"):
        sh("input keyevent 4")
        time.sleep(1)
        return
    raise StepError(f"unknown step {step}")


# ---------------------------------------------------------------- one capture: probe + dump + screenshot
def capture(pkg, tag, scale):
    summary = ""
    for _ in range(3):
        summary = sh(f"content call --uri content://{pkg}.swprobe --method scan", timeout=60)
        if "probe=ok" in summary:
            break
        time.sleep(3)
    raw = adb("exec-out", "run-as", pkg, "cat", "files/swprobe.json", binary=True)
    open(os.path.join(PROBE_DIR, f"{tag}_{scale}.json"), "wb").write(raw)
    sh("uiautomator dump /sdcard/gate_dump.xml", timeout=60)
    open(os.path.join(DUMP_DIR, f"{tag}_{scale}.xml"), "wb").write(adb("exec-out", "cat", "/sdcard/gate_dump.xml", binary=True))
    open(os.path.join(EVID_DIR, f"{tag}_{scale}.png"), "wb").write(adb("exec-out", "screencap", "-p", binary=True))
    return summary.strip()


def open_screen(pkg, component, scale, tag):
    """Start one control screen, ask the probe. Returns the probe summary text."""
    sh(f"settings put system font_scale {scale}")
    sh(f"am force-stop {pkg}")
    sh("logcat -c")
    sh(f"am start -W -n {component}", timeout=90)
    time.sleep(4)
    return capture(pkg, tag, scale)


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


# ---------------------------------------------------------------- control app
def control(apk):
    pkg = "org.scanwhirl.gatecontrol"
    prepare(apk, "ctl-device-match")
    try:
        s = open_screen(pkg, f"{pkg}/.ControlMainActivity", "1.0", "ctl_main")
        wired("ctl-probe-wired", s, os.path.join(PROBE_DIR, "ctl_main_1.0.json"), True)
        run(PY + ["gate/probe_check.py", "control", "--json", "work/probe/ctl_main_1.0.json", "--screen", "main", "--name", "ctl-probe-main-1.0"])
        open_screen(pkg, f"{pkg}/.ControlMainActivity", "2.0", "ctl_main")
        run(PY + ["gate/probe_check.py", "control", "--json", "work/probe/ctl_main_2.0.json", "--screen", "main", "--name", "ctl-probe-main-2.0"])
        import dump_check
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
        open_screen(pkg, f"{pkg}/.ControlSwapActivity", "1.0", "ctl_swap")
        swap_capture("ctl_swap")
        run(PY + ["gate/swap_check.py", "control", "--json", "work/probe/swap_ctl_swap.json", "--name", "ctl-swap-device"])
        open_screen(pkg, f"{pkg}/.ControlOffscreenActivity", "1.0", "ctl_offscreen")
        run(PY + ["gate/probe_check.py", "control", "--json", "work/probe/ctl_offscreen_1.0.json", "--screen", "offscreen", "--name", "ctl-probe-offscreen-1.0"])
        open_screen(pkg, f"{pkg}/.ControlScrollActivity", "1.0", "ctl_scroll")
        run(PY + ["gate/probe_check.py", "control", "--json", "work/probe/ctl_scroll_1.0.json", "--screen", "scroll", "--name", "ctl-probe-scroll-1.0"])
        open_screen(pkg, f"{pkg}/.ControlDialogActivity", "1.0", "ctl_dialog")
        run(PY + ["gate/probe_check.py", "control", "--json", "work/probe/ctl_dialog_1.0.json", "--screen", "dialog", "--name", "ctl-probe-dialog-1.0"])
        for scale in SCALES:
            open_screen(pkg, f"{pkg}/.ControlOverlapActivity", scale, "ctl_overlap")
            run(PY + ["gate/probe_check.py", "overlap-control", "--json", f"work/probe/ctl_overlap_{scale}.json", "--name", f"ctl-probe-overlap-{scale}"])
    finally:
        restore()


# ---------------------------------------------------------------- the app under test
def push_seeds(pkg):
    """Fictional files go to the phone once; each chain copies the ones it needs into the app's library with run-as (debug build only)."""
    local = os.path.join(ROOT, "work", "seed")
    shutil.rmtree(local, ignore_errors=True)
    made = seed_pdfs.build(local)
    sh("rm -rf /data/local/tmp/sw_seed; mkdir -p /data/local/tmp/sw_seed")
    sets = {}
    for i, (seed, name) in enumerate(made):
        tmp = f"/data/local/tmp/sw_seed/{i}.pdf"
        adb("push", os.path.join(local, name), tmp, timeout=120, check=True)
        sets.setdefault(seed, []).append((tmp, name))
    return sets


def seed_library(pkg, sets, seed):
    sh(f"run-as {pkg} sh -c 'rm -rf files/documents; mkdir -p files/documents'")
    for tmp, name in sets.get(seed, []):
        sh(f"run-as {pkg} sh -c 'cat {tmp} > \"files/documents/{name}\"'")


def write_open(sid, scale, ok, reason=""):
    with open(os.path.join(OPEN_DIR, f"{sid}_{scale}.open.json"), "w", encoding="utf-8") as fh:
        json.dump(dict(id=sid, scale=scale, ok=ok, reason=reason), fh)


def start_app(pkg, component):
    """Start without waiting on the system (am start -W once hung for 90 s), then poll until the app has the focus."""
    sh(f"am start -n {component}", timeout=30)
    end = time.time() + 75
    while time.time() < end:
        if pkg in sh("dumpsys window | grep -E 'mCurrentFocus|mFocusedApp'", timeout=30):
            time.sleep(3)
            return True
        time.sleep(2)
    return False


def save_failure(sid, scale):
    """Keep what the screen looked like and the last log lines when a screen could not be opened."""
    try:
        sh("uiautomator dump /sdcard/gate_fail.xml", timeout=60)
        open(os.path.join(DUMP_DIR, f"FAILED_{sid}_{scale}.xml"), "wb").write(adb("exec-out", "cat", "/sdcard/gate_fail.xml", binary=True))
        open(os.path.join(EVID_DIR, f"FAILED_{sid}_{scale}.png"), "wb").write(adb("exec-out", "screencap", "-p", binary=True))
        open(os.path.join(EVID_DIR, f"FAILED_{sid}_{scale}.log"), "wb").write(adb("logcat", "-d", "-t", "300", binary=True, timeout=60))
    except Exception:
        pass


def swap_capture(sid):
    """Exact pixel counts of the real screen (raw framebuffer, no PNG decoding): old looks' colours and the loud look's colours."""
    import swap_check
    raw = adb("exec-out", "screencap", binary=True, timeout=90)
    res = swap_check.count_raw(raw, W, H)
    with open(os.path.join(PROBE_DIR, f"swap_{sid}.json"), "w", encoding="utf-8") as fh:
        json.dump(res, fh)
    return res


def seed_loud_look(pkg):
    """The app reads its look from its own preferences: write 'loud' there (debug build only registers that look)."""
    local = os.path.join(ROOT, "work", "swap_prefs.xml")
    os.makedirs(os.path.dirname(local), exist_ok=True)
    with open(local, "w", encoding="utf-8") as fh:
        fh.write("<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n    <string name=\"mode\">loud</string>\n</map>\n")
    adb("push", local, "/data/local/tmp/swap_prefs.xml", timeout=60, check=True)
    sh(f"run-as {pkg} sh -c 'mkdir -p shared_prefs; cat /data/local/tmp/swap_prefs.xml > shared_prefs/scanwhirl_ui.xml'")


def run_chain(pkg, chain, scale, sets, first, loud=False):
    started = False
    for attempt in (1, 2):  # a stalled emulator (the app sat on its splash for 75 s) gets ONE retry; the evidence of each stall is kept
        sh("input keyevent 3")  # home: closes a keyboard left open by the previous chain
        sh(f"am force-stop {pkg}")
        sh(f"pm clear {pkg}")
        seed_library(pkg, sets, chain["seed"])
        if loud:
            seed_loud_look(pkg)
        sh("logcat -c")
        started = start_app(pkg, f"{pkg}/{chain['activity']}")
        if started:
            break
        save_failure(f"{chain['id']}_start{attempt}", scale)
    mark = "_loud" if loud else ""  # the loud-look run uses its own file names, so it never overwrites the normal results
    if not started:
        for scr in chain["screens"]:
            write_open(scr["id"] + mark, scale, False, "the app did not come to the front within 75 s of starting it")
        save_failure(chain["id"], scale)
        return
    failed_at = None
    for scr in chain["screens"]:
        sid = scr["id"]
        if failed_at:
            write_open(sid + mark, scale, False, f"not reached: '{failed_at}' failed before it in the same chain")
            continue
        try:
            for step in scr["steps"]:
                do_step(step)
            time.sleep(2.5)
            summary = capture(pkg, f"app_{sid}{mark}", scale)
            ok = "probe=ok" in summary
            write_open(sid + mark, scale, ok, "" if ok else "probe did not answer: " + summary[:120])
            if loud:
                swap_capture(sid)
            if first and sid == "library" and scale == SCALES[0] and not loud:
                wired("app-probe-wired", summary, os.path.join(PROBE_DIR, f"app_{sid}_{scale}.json"), True)
        except Exception as e:  # StepError or anything unexpected: this screen failed, the rest of the run goes on
            failed_at = sid
            write_open(sid + mark, scale, False, str(e) if isinstance(e, StepError) else f"{e.__class__.__name__}: {e}")
            save_failure(sid + mark, scale)


def app(apk, pkg, phase="all"):
    from screens_check import screens
    spec = screens()["app"]
    if pkg != spec["package"]:
        common.broken(f"--package {pkg} is not the package in gate/screens.json ({spec['package']})")
    prepare(apk, "app-device-match")
    try:
        sets = push_seeds(pkg)
        for scale in (SCALES if phase == "all" else [s for s in SCALES if s == phase]):  # CI runs the phases in parallel jobs
            sh(f"settings put system font_scale {scale}")
            for i, chain in enumerate(spec["chains"]):
                run_chain(pkg, chain, scale, sets, first=(i == 0))
            run(PY + ["gate/screens_check.py", "opened", "--scale", scale, "--name", f"app-screens-opened-{scale}"])
            run(PY + ["gate/probe_check.py", "screens", "--kind", "probe", "--scale", scale, "--name", f"app-probe-{scale}"])
            run(PY + ["gate/probe_check.py", "screens", "--kind", "overlap", "--scale", scale, "--name", f"app-overlap-{scale}"])
            run(PY + ["gate/probe_check.py", "screens", "--kind", "c48", "--scale", scale, "--name", f"app-c48-{scale}"])
            run(PY + ["gate/dump_check.py", "--screens-scale", scale, "--density", str(DEV["density"]), "--package", pkg, "--name", f"app-dump-{scale}"])
        # theme-swap gate: the main screens again, in the garish debug-only look, at font 1.0
        if phase in ("all", "loud"):
            import swap_check
            sh("settings put system font_scale 1.0")
            for chain in spec["chains"]:
                if chain["id"] in swap_check.LOUD_CHAINS:
                    run_chain(pkg, chain, "1.0", sets, first=False, loud=True)
            run(PY + ["gate/swap_check.py", "screens", "--name", "app-swap-colours"])
    finally:
        restore()


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("mode", choices=["control", "app"])
    ap.add_argument("--apk", required=True)
    ap.add_argument("--package")
    ap.add_argument("--phase", choices=["all", "1.0", "2.0", "loud"], default="all", help="app mode: which part to run (CI runs one phase per parallel job)")
    a = ap.parse_args()
    if a.mode == "control":
        control(a.apk)
    else:
        if not a.package:
            common.broken("app mode needs --package")
        app(a.apk, a.package, a.phase)


if __name__ == "__main__":
    main()
