#!/usr/bin/env python3
"""gate/dump_check.py - LEAD-OWNED. The touch-target gate: every clickable node in a uiautomator dump must be at least 48 x 48 dp.

The uiautomator dump is the measure (toolkit-neutral, produced by the OS, not by app code).
Usage:  python -I gate/dump_check.py --dump work/dumps/x.xml --density 480 --package com.scanwhirl.app.v3test --name app-dump-1.0
        python -I gate/dump_check.py --screens-scale 1.0 --density 480 --package com.scanwhirl.app.v3test --name app-dump-1.0   (every screen of gate/screens.json)
The density is the real one of the phone (gate/config.json "device"): 48 dp = 144 px at 480 dpi.
"""
import argparse
import os
import re
import sys
import xml.etree.ElementTree as ET

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))  # -I removes the script dir from sys.path
import common

MIN_DP = 48
BOUNDS = re.compile(r"\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]")


def small_targets(xml_text, density, package=None, min_dp=MIN_DP):
    """Return (n_targets, list of small ones). density in dpi (e.g. 420)."""
    root = ET.fromstring(xml_text)
    min_px = min_dp * density / 160.0 - 1.0  # one pixel of rounding slack, nothing more
    n = 0
    bad = []
    for el in root.iter("node"):
        if package and el.get("package") != package:
            continue
        cls = el.get("class", "")
        touch = el.get("clickable") == "true" or el.get("long-clickable") == "true" or el.get("checkable") == "true" or cls.endswith("EditText")
        if not touch:
            continue
        m = BOUNDS.match(el.get("bounds", ""))
        if not m:
            continue
        l, t, r, b = map(int, m.groups())
        w, h = r - l, b - t
        if w <= 0 or h <= 0:
            continue
        n += 1
        if w < min_px or h < min_px:
            bad.append(dict(w_dp=round(w * 160.0 / density, 1), h_dp=round(h * 160.0 / density, 1),
                            id=el.get("resource-id", ""), desc=el.get("content-desc", ""), text=(el.get("text", "") or "")[:30], cls=cls))
    return n, bad


def screens(a):
    """Every probed screen of the app (gate/screens.json) at one font scale. A screen with no dump counts as FAIL."""
    from screens_check import screens as load, probed_ids
    ids = probed_ids(load()["app"])
    bad, total = [], 0
    for sid in ids:
        p = os.path.join(common.ROOT, "work", "dumps", f"app_{sid}_{a.screens_scale}.xml")
        try:
            n, small = small_targets(open(p, encoding="utf-8").read(), a.density, a.package)
        except Exception as e:
            bad.append(f"{sid}: no readable dump ({e.__class__.__name__})")
            continue
        total += n
        if n == 0:
            bad.append(f"{sid}: dump has no clickable node")
        for b in small:
            who = b["id"] or b["desc"] or b["text"]
            bad.append(f"{sid}: {b['w_dp']}x{b['h_dp']} dp {who}")
    ok = not bad
    common.record(a.name, ok, f"{len(ids)} screens, {total} on-screen touch targets, 0 under {MIN_DP} dp at {a.density} dpi" if ok else f"{len(bad)} problems (on-screen targets only): " + "; ".join(bad[:5]))
    return ok


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--dump")
    ap.add_argument("--screens-scale")
    ap.add_argument("--density", type=int, required=True)
    ap.add_argument("--package")
    ap.add_argument("--name", required=True)
    a = ap.parse_args()
    if a.screens_scale:
        sys.exit(0 if screens(a) else 1)
    try:
        xml = open(a.dump, encoding="utf-8").read()
        n, bad = small_targets(xml, a.density, a.package)
    except Exception as e:  # a missing or unreadable dump is a broken gate, never a pass
        common.record(a.name, False, f"could not read the dump: {e}")
        sys.exit(2)
    if n == 0:
        common.record(a.name, False, "dump has no clickable node at all (screen not captured?)")
        sys.exit(1)
    ok = not bad
    detail = f"{n} touch targets, {len(bad)} under {MIN_DP} dp"
    if bad:
        detail += ": " + "; ".join(f"{b['w_dp']}x{b['h_dp']} dp {b['id'] or b['desc'] or b['text']}" for b in bad[:8])
    common.record(a.name, ok, detail, extra=dict(targets=n, small=bad))
    sys.exit(0 if ok else 1)


if __name__ == "__main__":
    main()
