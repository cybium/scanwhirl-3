#!/usr/bin/env python3
"""gate/controls_offline.py - LEAD-OWNED. Negative controls that need no phone and no emulator.

A gate that can never fail is not a gate. Each control feeds a gate something known to be bad and requires the gate to
say so (and feeds it something good and requires silence). Results go to work/gate-out/ctl-*.status.json.
Run: python -I gate/controls_offline.py
"""
import json
import os
import subprocess
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))  # -I removes the script dir from sys.path
import common
import dump_check
import forbidden
import apk_check
import probe_check
import premerge

HERE = common.HERE


def static_cases():
    base = os.path.join(HERE, "fixtures", "static")
    problems = []
    cases = sorted(d for d in os.listdir(base) if os.path.isdir(os.path.join(base, d)))
    for c in cases:
        root = os.path.join(base, c)
        exp = json.load(open(os.path.join(root, "expect.json"), encoding="utf-8"))
        v, _n = forbidden.scan(["app/src"], root=root)
        block = {x["rule"] for x in v if x["level"] == "block"}
        review = {x["rule"] for x in v if x["level"] == "review"}
        for rule in exp["fire"]:
            if rule not in block:
                problems.append(f"{c}: rule '{rule}' NOT caught (got {sorted(block)})")
        if exp["clean"] and block:
            problems.append(f"{c}: expected clean but got {sorted(block)}")
        for rule in exp.get("review", []):
            if rule not in review:
                problems.append(f"{c}: review rule '{rule}' not listed")
    return len(cases), problems


def static_controls():
    n, problems = static_cases()
    # the gate must refuse a path outside the repo (the old gate accepted '..')
    r = subprocess.run([sys.executable, "-I", os.path.join(HERE, "forbidden.py"), "--paths", ".."], stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True, timeout=60)
    if r.returncode != 2:
        problems.append(f"--paths .. was not refused (exit {r.returncode})")
    r = subprocess.run([sys.executable, "-I", os.path.join(HERE, "forbidden.py"), "--json", "x.json"], stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True, timeout=60)
    if r.returncode != 2 or os.path.exists(os.path.join(common.ROOT, "x.json")):
        problems.append("--json option still exists or wrote a file")
    return n, problems


def dump_controls(min_dp=dump_check.MIN_DP):
    fx = os.path.join(HERE, "fixtures", "dump")
    rd = lambda n: open(os.path.join(fx, n), encoding="utf-8").read()
    problems = []
    n, bad = dump_check.small_targets(rd("small_target.xml"), 420, "fx.app", min_dp)
    if len(bad) != 1 or "small" not in bad[0]["desc"]:
        problems.append(f"40 dp target not caught exactly once: {bad}")
    n, bad = dump_check.small_targets(rd("good.xml"), 420, "fx.app", min_dp)
    if bad or n != 2:
        problems.append(f"good dump wrongly flagged or miscounted: n={n} bad={bad}")
    n, bad = dump_check.small_targets(rd("small_wide.xml"), 420, "fx.app", min_dp)
    if len(bad) != 1:
        problems.append("a wide but only 100 px (38 dp) high target was not caught")
    n, bad = dump_check.small_targets(rd("small_target.xml"), 420, "other.pkg")
    if n != 0:
        problems.append("package filter did not exclude other packages")
    return problems


def mutation():
    """Each control must be load-bearing: break the gate on purpose and the control must notice."""
    problems = []
    orig = list(forbidden.RULES)
    for rid in [r[0] for r in orig]:
        forbidden.RULES[:] = [r for r in orig if r[0] != rid]
        if not static_cases()[1]:
            problems.append(f"static rule '{rid}' can be deleted and no control notices")
    forbidden.RULES[:] = orig
    sp, dp, pal = set(forbidden.ALLOWED_SP), set(forbidden.ALLOWED_DP), set(forbidden.PALETTE)
    forbidden.ALLOWED_SP |= {13}
    if not static_cases()[1]:
        problems.append("type-scale check can be loosened and no control notices")
    forbidden.ALLOWED_SP = sp
    forbidden.ALLOWED_DP |= {7}
    if not static_cases()[1]:
        problems.append("dp grid check can be loosened and no control notices")
    forbidden.ALLOWED_DP = dp
    forbidden.PALETTE |= {"123456"}
    if not static_cases()[1]:
        problems.append("palette check can be loosened and no control notices")
    forbidden.PALETTE = pal
    if not dump_controls(min_dp=0):
        problems.append("48 dp threshold can be set to 0 and no control notices")
    real = probe_check.findings
    probe_check.findings = lambda probe, allowed: []
    if not probe_check.selftest():
        problems.append("probe decision logic can be made blind and no control notices")
    probe_check.findings = real
    locked = list(premerge.LOCKED)
    premerge.LOCKED[:] = []
    if not premerge.selftest():
        problems.append("locked-path list can be emptied and no control notices")
    premerge.LOCKED[:] = locked
    return problems

def main():
    n, p = static_controls()
    results = [common.record("ctl-static", not p, f"{n} fixture cases behave; path-escape and --json refused" if not p else "; ".join(p))]
    p = dump_controls()
    results.append(common.record("ctl-dump", not p, "40 dp target and 38 dp bar caught, 48+ dp targets pass, package filter works" if not p else "; ".join(p)))
    p = probe_check.selftest()
    results.append(common.record("ctl-probe-logic", not p, "decision logic catches clipped/off-scale/empty fixtures, passes the clean one" if not p else "; ".join(p)))
    p = premerge.selftest()
    results.append(common.record("ctl-premerge", not p, "locked-path changes caught (gate, workflow, docs, tools, .opencode, 3 gradle files), tagged and plain pass" if not p else "; ".join(p)))
    p = apk_check.selftest()
    results.append(common.record("ctl-apk", not p, "INTERNET and probe-presence decisions behave on fixtures" if not p else "; ".join(p)))
    p = mutation()
    results.append(common.record("ctl-mutation", not p, "every rule, threshold and list was broken on purpose and a control noticed each time" if not p else "; ".join(p)))
    sys.exit(0 if all(results) else 1)


if __name__ == "__main__":
    main()