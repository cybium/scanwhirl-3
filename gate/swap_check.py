#!/usr/bin/env python3
"""gate/swap_check.py - LEAD-OWNED. The theme-swap gate.

A look (Cyan Dark, Cyan Light, later Gold ...) must be pure data. To prove it, the app is opened in a deliberately garish debug-only look
(app/src/debug/.../LoudTokens.java) and the main screens are photographed. If ANY pixel still has an exact colour of a real look, some
view kept its own colour instead of asking the theme, and the gate fails.

  python -I gate/swap_check.py screens --name app-swap-colours      judge the loud-look screens that device_run.py photographed
  python -I gate/swap_check.py control --json F --name N            the control screen paints one old colour and one loud colour: both must be counted
  python -I gate/swap_check.py selftest --name N                    offline: known good and bad pixel counts
"""
import argparse
import array
import collections
import glob
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))  # -I removes the script dir from sys.path
import common

THEME_DIR = os.path.join(common.ROOT, "app", "src", "main", "java", "org", "scanwhirl", "app", "ui", "theme")
LOUD_FILE = os.path.join(common.ROOT, "app", "src", "debug", "java", "org", "scanwhirl", "app", "ui", "theme", "LoudTokens.java")
ARGB = re.compile(r"0x([0-9A-Fa-f]{2})([0-9A-Fa-f]{6})\b")
LOUD_CHAINS = ["chain_library", "chain_detail", "chain_result", "chain_gallery", "chain_gallery_overlays_first"]
TOLERANCE_OLD = 40   # exact old-colour pixels allowed per screen (a real leftover is thousands)
MIN_LOUD = 500       # exact loud-colour pixels required per screen (proves the loud look reached it)
NEUTRAL = {"FFFFFF", "000000"}  # pictures of pages are white and black; never judged


def colours_in(path):
    """Opaque colours (alpha FF) written as 0xAARRGGBB in one file, as 'RRGGBB'."""
    try:
        text = open(path, encoding="utf-8").read()
    except OSError:
        return set()
    return {m.group(2).upper() for m in ARGB.finditer(text) if m.group(1).upper() == "FF"}


def loud_colours():
    return colours_in(LOUD_FILE) - NEUTRAL


def old_colours():
    """Every colour of every real look (the palette files next to Tokens.java), minus the loud ones and the neutrals."""
    real = set()
    for f in glob.glob(os.path.join(THEME_DIR, "*Tokens.java")):
        if os.path.basename(f) != "Tokens.java":
            real |= colours_in(f)
    return real - loud_colours() - NEUTRAL


def as_int(rgb):
    r, g, b = int(rgb[0:2], 16), int(rgb[2:4], 16), int(rgb[4:6], 16)
    return r | (g << 8) | (b << 16) | (0xFF << 24)  # RGBA bytes read as a little-endian 32-bit number


def count_raw(raw, w, h, old=None, loud=None):
    """raw = `adb exec-out screencap` (no -p): a small header, then w*h RGBA pixels. Returns the exact-pixel counts."""
    old = sorted(old_colours() if old is None else old)
    loud = sorted(loud_colours() if loud is None else loud)
    body = w * h * 4
    head = len(raw) - body
    if head not in (12, 16):
        return dict(error=f"unexpected screenshot size: {len(raw)} bytes for {w}x{h} (header would be {head})")
    px = array.array("I")
    px.frombytes(raw[head:head + body])
    if sys.byteorder == "big":
        px.byteswap()
    c = collections.Counter(px)
    o = {k: c.get(as_int(k), 0) for k in old}
    l = {k: c.get(as_int(k), 0) for k in loud}
    return dict(old={k: v for k, v in o.items() if v}, loud={k: v for k, v in l.items() if v},
                old_total=sum(o.values()), loud_total=sum(l.values()), pixels=w * h)


def judge(res):
    """(ok, detail) for one screen of the loud-look run."""
    if res is None:
        return False, "no pixel count (the screen was not photographed)"
    if "error" in res:
        return False, res["error"]
    if res["old_total"] > TOLERANCE_OLD:
        worst = sorted(res["old"].items(), key=lambda kv: -kv[1])[:4]
        return False, f"{res['old_total']} pixels still have an old look's colour (more than {TOLERANCE_OLD}): " + ", ".join(f"#{k} x{v}" for k, v in worst)
    if res["loud_total"] < MIN_LOUD:
        return False, f"only {res['loud_total']} pixels have the loud look's colours (need {MIN_LOUD}): the loud look did not reach this screen"
    return True, f"{res['old_total']} old-colour pixels, {res['loud_total']} loud-colour pixels"


def expected_ids():
    from screens_check import screens
    ids = []
    for c in screens()["app"]["chains"]:
        if c["id"] in LOUD_CHAINS:
            ids += [s["id"] for s in c["screens"]]
    return ids


def screens_main(name):
    bad, rows, n = [], [], 0
    for sid in expected_ids():
        p = os.path.join(common.ROOT, "work", "probe", f"swap_{sid}.json")
        res = None
        if os.path.exists(p):
            try:
                res = json.load(open(p, encoding="utf-8"))
            except Exception:
                res = dict(error="unreadable pixel count")
        ok, d = judge(res)
        n += 1
        if not ok:
            bad.append(f"{sid}: {d}")
    ok = not bad
    common.record(name, ok, f"{n} screens opened in the loud look, no old colour left" if ok else f"{len(bad)} of {n} screens: " + "; ".join(bad[:4]))
    return ok


def selftest():
    """Known pixel buffers with known answers. The header is 12 bytes like the real screencap."""
    w, h = 100, 100
    head = bytes(12)
    old = ["171E22"]
    loud = ["B5F000"]

    def buf(old_n, loud_n):
        px = array.array("I", [as_int("123456")] * (w * h))
        for i in range(old_n):
            px[i] = as_int("171E22")
        for i in range(loud_n):
            px[w * h - 1 - i] = as_int("B5F000")
        return head + px.tobytes()

    bad = []
    cases = [("clean", 0, 1000, True), ("old colour left", 500, 1000, False), ("loud look missing", 0, 3, False),
             ("a few stray pixels", 30, 1000, True), ("just over the allowance", TOLERANCE_OLD + 1, 1000, False)]
    for label, o, l, want in cases:
        ok, d = judge(count_raw(buf(o, l), w, h, old, loud))
        if ok != want:
            bad.append(f"{label}: expected {'PASS' if want else 'FAIL'} got {'PASS' if ok else 'FAIL'} ({d})")
    if judge(count_raw(b"\0" * 50, w, h, old, loud))[0]:
        bad.append("a screenshot of the wrong size was accepted")
    if judge(None)[0]:
        bad.append("a missing pixel count was accepted")
    if not old_colours() or not loud_colours():
        bad.append(f"the colour lists are empty (old {len(old_colours())}, loud {len(loud_colours())})")
    if old_colours() & loud_colours():
        bad.append("an old colour is also a loud colour")
    return bad


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("mode", choices=["screens", "control", "selftest"])
    ap.add_argument("--json")
    ap.add_argument("--name", required=True)
    a = ap.parse_args()
    if a.mode == "selftest":
        bad = selftest()
        common.record(a.name, not bad, "pixel counting and the verdict catch a leftover old colour, a missing loud look, a wrong-size or missing screenshot" if not bad else "; ".join(bad))
        sys.exit(1 if bad else 0)
    if a.mode == "screens":
        sys.exit(0 if screens_main(a.name) else 1)
    try:
        res = json.load(open(a.json, encoding="utf-8"))
    except Exception as e:
        common.record(a.name, False, f"no readable pixel count: {e}")
        sys.exit(1)
    if "error" in res or res.get("old_total", 0) < 10000 or res.get("loud_total", 0) < 10000:
        common.record(a.name, False, f"the control screen paints a large old-colour block and a large loud-colour block; counted: {json.dumps(res)[:200]}")
        sys.exit(1)
    common.record(a.name, True, f"the real emulator screen gives exact colours: {res['old_total']} old-colour and {res['loud_total']} loud-colour pixels counted")


if __name__ == "__main__":
    main()
