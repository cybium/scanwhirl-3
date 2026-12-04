#!/usr/bin/env python3
"""gate/probe_check.py - LEAD-OWNED. Reads the JSON the on-device probe (gate/probe) wrote and decides.

Modes (one screen)
  app      every visible text must have NO clip finding; at font scale 1.0 every text size must be on the type scale;
           the probe must have run on the phone's screen (display record = gate/config.json "device").
  control  the negative-control app: each expectation in gate/control/expected.json must hold (bad labels reported,
           good labels not reported). A control that is not caught is a FAIL of the gate itself.
  overlap-control  the overlap control screen: every planted overlap is reported, no good neighbour is.
Modes (every listed screen of the app, gate/screens.json, at one font scale; a screen with no probe file counts as FAIL)
  screens  --kind probe|overlap|c48 --scale S --name N
             probe    clipping + type scale (as "app")
             overlap  two clickables, or text and another view that is not its parent, on the same pixels
             c48      REQUIRED: every clickable view, below the fold included, measured against 48 x 48 dp
  selftest the decision logic against fixture probe outputs with known answers
"""
import argparse
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))  # -I removes the script dir from sys.path
import common

MIN_DP = common.CFG["min_target_dp"]
SLACK_DP = 0.34  # one pixel at 480 dpi; the probe rounds to 0.1 dp


def display_problems(probe, dev=None):
    """The probe records what the app really laid out for. It must be the phone's screen."""
    dev = dev or common.CFG["device"]
    d = probe.get("display")
    if not d:
        return ["the probe output has no display record (old or tampered probe)"]
    w, h = (int(x) for x in dev["size"].split("x"))
    p = []
    if (d.get("width_px"), d.get("height_px")) != (w, h):
        p.append(f"app saw a {d.get('width_px')}x{d.get('height_px')} screen, the phone is {w}x{h}")
    if d.get("density_dpi") != dev["density"]:
        p.append(f"app saw {d.get('density_dpi')} dpi, the phone is {dev['density']}")
    if d.get("smallest_width_dp") != dev["width_dp"]:
        p.append(f"app saw {d.get('smallest_width_dp')} dp wide, the phone is {dev['width_dp']} dp")
    if d.get("sdk") != dev["api"]:
        p.append(f"app ran on API {d.get('sdk')}, the phone is API {dev['api']}")
    return p


def findings(probe, allowed_sp):
    """List of problems found in one probe result."""
    out = []
    fs = probe.get("font_scale", 1.0)
    for t in probe.get("texts", []):
        for k in t.get("clip_kinds", []):
            out.append(dict(kind=k, text=t["text"], cls=t.get("class", ""), id=t.get("id", "")))
        if abs(fs - 1.0) < 0.001:  # at font scale 1.0 size_sp is exactly the sp the code asked for
            sp = t.get("size_sp", 0)
            if abs(sp - round(sp)) >= 0.06 or round(sp) not in allowed_sp:
                out.append(dict(kind="type-scale", text=t["text"], cls=t.get("class", ""), id=t.get("id", ""), size_sp=sp))
    return out


def check_app(probe, allowed_sp):
    """Returns (ok, detail)."""
    n = len(probe.get("texts", []))
    if n == 0:
        return False, "probe saw no text at all (probe not working or screen empty)"
    dp = display_problems(probe)
    if dp:
        return False, "NOT THE PHONE'S SCREEN: " + "; ".join(dp)
    f = findings(probe, allowed_sp)
    scale_note = "" if abs(probe.get("font_scale", 1.0) - 1.0) < 0.001 else " (type scale not evaluated at this font scale)"
    if probe.get("windows") != "all-windows":  # dialogs and sheets would be invisible to the gate: coverage lost counts as a failure
        return False, "the probe could only see the activity window, not dialogs or sheets (hidden API blocked): the gate cannot be trusted"
    if f:
        shown = "; ".join(f"{x['kind']} '{x['text'][:28]}'" for x in f[:8])
        return False, f"{n} texts at font scale {probe.get('font_scale')}, {len(f)} problems: {shown}{scale_note}"
    return True, f"{n} texts at font scale {probe.get('font_scale')}, 0 problems{scale_note}"


def overlap_findings(probe):
    return list(probe.get("overlaps", []))


def check_overlap(probe):
    """Returns (ok, detail). A probe that did not look at any item, or has no overlap record, cannot give a pass."""
    if "overlaps" not in probe or "overlap_items" not in probe:
        return False, "the probe output has no overlap record (old or tampered probe)"
    dp = display_problems(probe)
    if dp:
        return False, "NOT THE PHONE'S SCREEN: " + "; ".join(dp)
    if probe["overlap_items"] == 0:
        return False, "the probe compared no text or clickable at all (screen empty or probe not working)"
    o = overlap_findings(probe)
    if o:
        shown = "; ".join(f"{x['kind']} '{x['a'][:20]}' / '{x['b'][:20]}' {x['w_dp']}x{x['h_dp']} dp" for x in o[:5])
        return False, f"{len(o)} overlaps among {probe['overlap_items']} items: {shown}"
    return True, f"{probe['overlap_items']} texts and touch targets compared, none on the same pixels"


def c48(probe, min_dp=MIN_DP):
    """Every clickable view of the tree (below the fold too), measured against min_dp. Returns (small outermost ones, nested ones, total)."""
    cl = probe.get("clickables", [])
    small, nested = [], []
    for c in cl:
        if c.get("nested"):
            nested.append(c)
        elif c["w_dp"] < min_dp - SLACK_DP or c["h_dp"] < min_dp - SLACK_DP:
            small.append(c)
    return small, nested, len(cl)


def name_of(c):
    return c.get("text") or c.get("desc") or c.get("id") or c.get("class", "").split(".")[-1]


def check_c48(probe):
    small, nested, n = c48(probe)
    if "clickables" not in probe:
        return False, "no clickable list in the probe output"
    bits = f"{n} clickable views, {len(small)} under {MIN_DP} dp"
    if small:
        bits += ": " + "; ".join(f"{name_of(c)[:24]} {c['w_dp']}x{c['h_dp']} dp{'' if c.get('on_screen') else ' (below the fold)'}" for c in small[:6])
    if nested:
        bits += f"; {len(nested)} nested inside another clickable (second TalkBack stop): " + ", ".join(name_of(c)[:20] for c in nested[:4])
    return (not small), bits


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


def check_overlap_control(probe, exp):
    """exp = {"must_find": [{"kind","a","b"}], "must_not_mention": [prefix]} ; a and b are label prefixes, in either order."""
    found = overlap_findings(probe)
    problems = []
    for m in exp["must_find"]:
        hit = [o for o in found if o["kind"] == m["kind"] and
               ((o["a"].startswith(m["a"]) and o["b"].startswith(m["b"])) or (o["a"].startswith(m["b"]) and o["b"].startswith(m["a"])))]
        if not hit:
            problems.append(f"NOT CAUGHT: {m['kind']} {m['a']} / {m['b']}")
    for pre in exp["must_not_mention"]:
        wrong = [o for o in found if o["a"].startswith(pre) or o["b"].startswith(pre)]
        if wrong:
            problems.append(f"FALSE ALARM on a good case: {wrong[0]['kind']} '{wrong[0]['a'][:24]}' / '{wrong[0]['b'][:24]}'")
    if "overlap_items" not in probe or probe["overlap_items"] == 0:
        problems.append("the probe compared no items")
    return (not problems), ("; ".join(problems) if problems else f"{len(exp['must_find'])} planted overlaps caught, good neighbours left alone ({probe['overlap_items']} items compared)")


def _load(n):
    return json.load(open(os.path.join(common.HERE, "fixtures", "probe", n), encoding="utf-8"))


def selftest():
    """Offline negative control for the clipping / type scale / wrong-screen decision: fixture probe outputs with known answers."""
    allowed = common.CFG["allowed_sp"]
    load = _load
    bad = []
    for name, want_ok in (("clean.json", True), ("clipped.json", False), ("offscale.json", False), ("empty.json", False),
                          ("wrongdisplay.json", False), ("nodisplay.json", False)):
        ok, detail = check_app(load(name), allowed)
        if ok != want_ok:
            bad.append(f"{name}: expected {'PASS' if want_ok else 'FAIL'} got {'PASS' if ok else 'FAIL'} ({detail})")
    return bad


def selftest_overlap():
    load = _load
    bad = []
    for name, want_ok in (("overlap_good.json", True), ("overlap_bad.json", False), ("overlap_missing.json", False), ("wrongdisplay.json", False)):
        ok, detail = check_overlap(load(name))
        if ok != want_ok:
            bad.append(f"overlap {name}: expected {'PASS' if want_ok else 'FAIL'} got {'PASS' if ok else 'FAIL'} ({detail})")
    return bad


def selftest_c48():
    load = _load
    bad = []
    small, nested, n = c48(load("c48.json"))
    if [name_of(c) for c in small] != ["Scan", "Tiny below the fold"] or [name_of(c) for c in nested] != ["Inner label"] or n != 6:
        bad.append(f"48 dp all-clickables logic wrong: small={[name_of(c) for c in small]} nested={[name_of(c) for c in nested]} n={n}")
    if check_c48(load("c48.json"))[0]:
        bad.append("48 dp all-clickables passed a list with small targets")
    return bad


def screen_results(kind, scale):
    """Run one decision over every probed screen of the app at one font scale. Returns (ok, detail, rows)."""
    from screens_check import screens, probed_ids
    ids = probed_ids(screens()["app"])
    allowed = common.CFG["allowed_sp"]
    rows, bad = [], []
    totals = 0
    for sid in ids:
        p = os.path.join(common.ROOT, "work", "probe", f"app_{sid}_{scale}.json")
        if not os.path.exists(p):
            bad.append(f"{sid}: no probe result (screen not opened)")
            rows.append((sid, "FAIL", "no probe result"))
            continue
        try:
            probe = json.load(open(p, encoding="utf-8"))
        except Exception as e:
            bad.append(f"{sid}: unreadable probe file")
            rows.append((sid, "FAIL", f"unreadable: {e}"))
            continue
        if kind == "probe":
            ok, d = check_app(probe, allowed)
            totals += len(probe.get("texts", []))
        elif kind == "overlap":
            ok, d = check_overlap(probe)
            totals += probe.get("overlap_items", 0)
        else:
            ok, d = check_c48(probe)
            totals += len(probe.get("clickables", []))
        rows.append((sid, "PASS" if ok else "FAIL", d))
        if not ok:
            bad.append(f"{sid}: {d}")
    return (not bad), totals, ids, bad, rows


def write_report(name, rows):
    os.makedirs(common.OUT, exist_ok=True)
    lines = [f"### {name}", "", "| screen | result | detail |", "|---|---|---|"]
    lines += [f"| {s} | {r} | {str(d).replace('|', '/')[:300]} |" for s, r, d in rows]
    text = "\n".join(lines) + "\n"
    with open(os.path.join(common.OUT, f"report-{name}.md"), "w", encoding="utf-8") as fh:
        fh.write(text)
    summ = os.environ.get("GITHUB_STEP_SUMMARY")
    if summ:
        with open(summ, "a", encoding="utf-8") as fh:
            fh.write(text + "\n")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("mode", choices=["app", "control", "overlap-control", "screens", "selftest"])
    ap.add_argument("--json")
    ap.add_argument("--screen")
    ap.add_argument("--kind", choices=["probe", "overlap", "c48"])
    ap.add_argument("--scale")
    ap.add_argument("--part", choices=["clip", "overlap", "c48"], default="clip")
    ap.add_argument("--name", required=True)
    a = ap.parse_args()
    allowed = common.CFG["allowed_sp"]
    if a.mode == "selftest":
        bad = {"clip": selftest, "overlap": selftest_overlap, "c48": selftest_c48}[a.part]()
        common.record(a.name, not bad, {"clip": "decision logic catches clipped/off-scale/empty/wrong-screen fixtures, passes the clean one",
                                        "overlap": "overlap logic catches overlapping clickables, a missing record and a wrong screen; passes touching neighbours",
                                        "c48": "all-clickables 48 dp logic finds the small and below-the-fold targets and lists nested ones"}[a.part] if not bad else "; ".join(bad))
        sys.exit(1 if bad else 0)
    if a.mode == "screens":
        ok, totals, ids, bad, rows = screen_results(a.kind, a.scale)
        word = {"probe": "texts", "overlap": "items compared", "c48": "clickable views"}[a.kind]
        if a.kind == "c48":
            detail = f"{len(ids)} screens, {totals} {word}, none under 48 dp at font scale {a.scale}" if ok else f"{len(bad)} of {len(ids)} screens have a clickable under 48 dp at font scale {a.scale}: " + "; ".join(bad[:4])
            common.record(a.name, ok, detail)
            write_report(a.name, rows)
            sys.exit(0 if ok else 1)
        detail = f"{len(ids)} screens, {totals} {word}, 0 problems at font scale {a.scale}" if ok else f"{len(bad)} of {len(ids)} screens have problems at font scale {a.scale}: " + "; ".join(bad[:4])
        common.record(a.name, ok, detail)
        write_report(a.name, rows)
        sys.exit(0 if ok else 1)
    try:
        probe = json.load(open(a.json, encoding="utf-8"))
    except Exception as e:
        common.record(a.name, False, f"no readable probe output: {e}")
        sys.exit(1)
    if a.mode == "app":
        ok, detail = check_app(probe, allowed)
    elif a.mode == "overlap-control":
        exp = json.load(open(os.path.join(common.ROOT, common.CFG["control_expected"]), encoding="utf-8"))["overlap"]
        ok, detail = check_overlap_control(probe, exp)
    else:
        exp = json.load(open(os.path.join(common.ROOT, common.CFG["control_expected"]), encoding="utf-8"))[a.screen]
        ok, detail = check_control(probe, exp, allowed, want_all_windows=(a.screen == "dialog"))
    common.record(a.name, ok, detail)
    sys.exit(0 if ok else 1)


if __name__ == "__main__":
    main()
