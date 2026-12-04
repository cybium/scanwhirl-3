#!/usr/bin/env python3
"""gate/probe_check.py - LEAD-OWNED. Reads the JSON the on-device probe (gate/probe) wrote and decides.

Modes
  app      every visible text must have NO clip finding; at font scale 1.0 every text size must be on the type scale.
  control  the negative-control app: each expectation in gate/control/expected.json must hold (bad labels reported,
           good labels not reported). A control that is not caught is a FAIL of the gate itself.
Usage:
  python -I gate/probe_check.py app     --json work/probe/app_1.0.json --name app-probe-1.0
  python -I gate/probe_check.py control --json work/probe/ctl_main_1.0.json --screen main --name ctl-probe-main-1.0
"""
import argparse
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))  # -I removes the script dir from sys.path
import common


def findings(probe, allowed_sp):
    """List of problems found in one probe result."""
    out = []
    fs = probe.get("font_scale", 1.0)
    for t in probe.get("texts", []):
        for k in t.get("clip_kinds", []):
            out.append(dict(kind=k, text=t["text"], cls=t.get("class", ""), id=t.get("id", "")))
        if abs(fs - 1.0) < 0.001 and round(t.get("size_sp", 0)) not in allowed_sp and abs(t.get("size_sp", 0) - round(t.get("size_sp", 0))) < 0.06:
            out.append(dict(kind="type-scale", text=t["text"], cls=t.get("class", ""), id=t.get("id", ""), size_sp=t.get("size_sp")))
        elif abs(fs - 1.0) < 0.001 and abs(t.get("size_sp", 0) - round(t.get("size_sp", 0))) >= 0.06:
            out.append(dict(kind="type-scale", text=t["text"], cls=t.get("class", ""), id=t.get("id", ""), size_sp=t.get("size_sp")))
    return out


def check_app(probe, allowed_sp):
    """Returns (ok, detail)."""
    n = len(probe.get("texts", []))
    if n == 0:
        return False, "probe saw no text at all (probe not working or screen empty)"
    f = findings(probe, allowed_sp)
    scale_note = "" if abs(probe.get("font_scale", 1.0) - 1.0) < 0.001 else " (type scale not evaluated at this font scale)"
    if probe.get("windows") != "all-windows":
        scale_note += " [WARNING: only the activity window was visible to the probe]"
    if f:
        shown = "; ".join(f"{x['kind']} '{x['text'][:28]}'" for x in f[:8])
        return False, f"{n} texts at font scale {probe.get('font_scale')}, {len(f)} problems: {shown}{scale_note}"
    return True, f"{n} texts at font scale {probe.get('font_scale')}, 0 problems{scale_note}"


def check_control(probe, expectations, allowed_sp, want_all_windows=False):
    problems = []
    if want_all_windows and probe.get("windows") != "all-windows":
        problems.append("probe could not see other windows (hidden API blocked)")
    fs = probe.get("font_scale", 1.0)
    seen = {t["text"]: t for t in probe.get("texts", [])}
    for ex in expectations:
        match = [t for k, t in seen.items() if k.startswith(ex["prefix"])]
        if not match:
            problems.append(f"{ex['prefix']}: label not found by the probe")
            continue
        t = match[0]
        kinds = t.get("clip_kinds", [])
        if "kinds" in ex and sorted(kinds) != sorted(ex["kinds"]):
            problems.append(f"{ex['prefix']}: expected exactly {ex['kinds']} got {kinds}")
        for k in ex.get("kinds_include", []):
            if k not in kinds:
                problems.append(f"{ex['prefix']}: NOT CAUGHT, expected '{k}' got {kinds}")
        if "kinds_any_prefix" in ex and not any(any(k.startswith(p) for p in ex["kinds_any_prefix"]) for k in kinds):
            problems.append(f"{ex['prefix']}: NOT CAUGHT, expected one of {ex['kinds_any_prefix']} got {kinds}")
        if ex.get("typescale_violation") and abs(fs - 1.0) < 0.001:
            got = [x for x in findings({"texts": [t], "font_scale": fs}, allowed_sp) if x["kind"] == "type-scale"]
            if not got:
                problems.append(f"{ex['prefix']}: NOT CAUGHT, off-scale text size {t.get('size_sp')} sp was not reported")
    return (not problems), ("; ".join(problems) if problems else f"{len(expectations)} expectations met")


def selftest():
    """Offline negative control for the decision logic: fixture probe outputs with known answers."""
    import os
    fx = os.path.join(common.HERE, "fixtures", "probe")
    allowed = common.CFG["allowed_sp"]
    cases = [("clean.json", True), ("clipped.json", False), ("offscale.json", False), ("empty.json", False)]
    bad = []
    for name, want_ok in cases:
        probe = json.load(open(os.path.join(fx, name), encoding="utf-8"))
        ok, detail = check_app(probe, allowed)
        if ok != want_ok:
            bad.append(f"{name}: expected {'PASS' if want_ok else 'FAIL'} got {'PASS' if ok else 'FAIL'} ({detail})")
    return bad


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("mode", choices=["app", "control", "selftest"])
    ap.add_argument("--json")
    ap.add_argument("--screen")
    ap.add_argument("--name", required=True)
    a = ap.parse_args()
    allowed = common.CFG["allowed_sp"]
    if a.mode == "selftest":
        bad = selftest()
        common.record(a.name, not bad, "decision logic catches clipped/off-scale/empty fixtures and passes the clean one" if not bad else "; ".join(bad))
        sys.exit(1 if bad else 0)
    try:
        probe = json.load(open(a.json, encoding="utf-8"))
    except Exception as e:
        common.record(a.name, False, f"no readable probe output: {e}")
        sys.exit(1)
    if a.mode == "app":
        ok, detail = check_app(probe, allowed)
    else:
        exp = json.load(open(os.path.join(common.ROOT, common.CFG["control_expected"]), encoding="utf-8"))[a.screen]
        ok, detail = check_control(probe, exp, allowed, want_all_windows=(a.screen == "dialog"))
    common.record(a.name, ok, detail)
    sys.exit(0 if ok else 1)


if __name__ == "__main__":
    main()
