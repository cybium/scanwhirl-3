#!/usr/bin/env python3
"""gate/dump_check.py - LEAD-OWNED. The touch-target gate: every clickable node in a uiautomator dump must be at least 48 x 48 dp.

The uiautomator dump is the measure (toolkit-neutral, produced by the OS, not by app code).
Usage:  python -I gate/dump_check.py --dump work/dumps/x.xml --density 480 --package com.scanwhirl.app.v3test --name app-dump-1.0
        python -I gate/dump_check.py --screens-scale 1.0 --density 480 --package com.scanwhirl.app.v3test --name app-dump-1.0   (every screen of gate/screens.json)
The density is the real one of the phone (gate/config.json "device"): 48 dp = 144 px at 480 dpi.
"""
import argparse
import json
import os
import re
import sys
import xml.etree.ElementTree as ET

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))  # -I removes the script dir from sys.path
import common

MIN_DP = 48
BOUNDS = re.compile(r"\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]")


def _walk(el, scrolls, out):
    """Collect every node with the scrollable ancestors' bounds that contain it."""
    for ch in el:
        if ch.tag != "node":
            continue
        m = BOUNDS.match(ch.get("bounds", ""))
        box = tuple(map(int, m.groups())) if m else None
        out.append((ch, box, list(scrolls)))
        _walk(ch, scrolls + ([box] if (ch.get("scrollable") == "true" and box) else []), out)


def small_targets(xml_text, density, package=None, min_dp=MIN_DP, probe_clickables=None, cleared=None):
    """Return (n_targets, list of small ones). density in dpi (e.g. 480).

    The dump gives only the VISIBLE part of a node. A button that is partly scrolled out of its scroll area shows up short
    although it is big (measured: 'Next page' 49.7 dp true, 37.7 dp in the dump). So a node that is small only on the side where it touches
    the edge of a scrolling ancestor is not judged by the dump alone: it passes only if the probe (probe_clickables, the true layout size)
    lists the same button at the full size; with no probe list, or a small true size, it FAILS as before.
    """
    root = ET.fromstring(xml_text)
    min_px = min_dp * density / 160.0 - 1.0  # one pixel of rounding slack, nothing more
    rows = []
    _walk(root, [], rows)
    n = 0
    bad = []
    for el, box, scrolls in rows:
        if package and el.get("package") != package:
            continue
        cls = el.get("class", "")
        touch = el.get("clickable") == "true" or el.get("long-clickable") == "true" or el.get("checkable") == "true" or cls.endswith("EditText")
        if not touch or not box:
            continue
        l, t, r, b = box
        w, h = r - l, b - t
        if w <= 0 or h <= 0:
            continue
        n += 1
        if w >= min_px and h >= min_px:
            continue
        label = el.get("content-desc", "") or el.get("text", "") or ""
        entry = dict(w_dp=round(w * 160.0 / density, 1), h_dp=round(h * 160.0 / density, 1),
                     id=el.get("resource-id", ""), desc=el.get("content-desc", ""), text=(el.get("text", "") or "")[:30], cls=cls)
        cut_v = h < min_px and w >= min_px and any(t == s[1] or b == s[3] for s in scrolls)
        cut_h = w < min_px and h >= min_px and any(l == s[0] or r == s[2] for s in scrolls)
        if (cut_v or cut_h) and probe_clickables is not None:
            true = [c for c in probe_clickables if not c.get("nested") and label and label in ((c.get("desc") or ""), (c.get("text") or ""), (c.get("hint") or ""))]
            if true and all(c["w_dp"] >= min_dp - 0.34 and c["h_dp"] >= min_dp - 0.34 for c in true):
                if cleared is not None:
                    cleared.append(dict(entry, true=f"{true[0]['w_dp']}x{true[0]['h_dp']}"))
                continue
            entry["why"] = "cut by a scrolling area and the probe does not confirm the full size"
        bad.append(entry)
    return n, bad

def NO_BUTTONS_OK():
    """Screens the registry says have no button on purpose (a sheet that only shows a picture closes by tapping outside or Back)."""
    from screens_check import screens as load
    ok = set()
    for c in load()["app"]["chains"]:
        for s in c["screens"]:
            if s.get("no_buttons_by_design"):
                ok.add(s["id"])
    return ok


def screens(a):
    """Every probed screen of the app (gate/screens.json) at one font scale. A screen with no dump counts as FAIL."""
    from screens_check import screens as load, probed_ids
    ids = probed_ids(load()["app"])
    bad, total, cleared = [], 0, []
    for sid in ids:
        p = os.path.join(common.ROOT, "work", "dumps", f"app_{sid}_{a.screens_scale}.xml")
        try:
            probe_p = os.path.join(common.ROOT, "work", "probe", f"app_{sid}_{a.screens_scale}.json")
            try:
                clickables = json.load(open(probe_p, encoding="utf-8")).get("clickables")
            except Exception:
                clickables = None
            n, small = small_targets(open(p, encoding="utf-8").read(), a.density, a.package, probe_clickables=clickables, cleared=cleared)
        except Exception as e:
            bad.append(f"{sid}: no readable dump ({e.__class__.__name__})")
            continue
        total += n
        if n == 0 and sid not in NO_BUTTONS_OK():
            bad.append(f"{sid}: dump has no clickable node")
        for b in small:
            who = b["id"] or b["desc"] or b["text"]
            bad.append(f"{sid}: {b['w_dp']}x{b['h_dp']} dp {who}")
    ok = not bad
    common.record(a.name, ok, f"{len(ids)} screens, {total} on-screen touch targets, 0 under {MIN_DP} dp at {a.density} dpi" + (f" ({len(cleared)} cut by a scroll edge, full size confirmed by the probe)" if cleared else "") if ok else f"{len(bad)} problems (on-screen targets only): " + "; ".join(bad[:5]))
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
