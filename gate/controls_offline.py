#!/usr/bin/env python3
"""gate/controls_offline.py - LEAD-OWNED. Negative controls that need no phone and no emulator.

A gate that can never fail is not a gate. Each control feeds a gate something known to be bad and requires the gate to
say so (and feeds it something good and requires silence). Results go to work/gate-out/ctl-*.status.json.
Run: python -I gate/controls_offline.py
"""
import json
import os
import re
import subprocess
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))  # -I removes the script dir from sys.path
import common
import dump_check
import forbidden
import apk_check
import probe_check
import premerge
import device_check
import screens_check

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
    dpi = common.CFG["device"]["density"]  # the phone's real density: 48 dp = 144 px at 480 dpi
    n, bad = dump_check.small_targets(rd("small_target.xml"), dpi, "fx.app", min_dp)
    if len(bad) != 1 or "small" not in bad[0]["desc"]:
        problems.append(f"40 dp target not caught exactly once: {bad}")
    n, bad = dump_check.small_targets(rd("good.xml"), dpi, "fx.app", min_dp)
    if bad or n != 2:
        problems.append(f"good dump wrongly flagged or miscounted: n={n} bad={bad}")
    n, bad = dump_check.small_targets(rd("small_wide.xml"), dpi, "fx.app", min_dp)
    if len(bad) != 1:
        problems.append("a wide but only 100 px (38 dp) high target was not caught")
    n, bad = dump_check.small_targets(rd("small_target.xml"), dpi, "other.pkg")
    if n != 0:
        problems.append("package filter did not exclude other packages")
    # a button cut by the edge of a scrolling area looks short in the dump: judged by the probe's true size, never waved through
    big, small = json.loads(rd("clipped_edge_probe_big.json")), json.loads(rd("clipped_edge_probe_small.json"))
    cleared = []
    n, bad = dump_check.small_targets(rd("clipped_edge.xml"), dpi, "fx.app", min_dp, probe_clickables=big, cleared=cleared)
    if bad or len(cleared) != 1:
        problems.append(f"a 49.7 dp button cut by a scroll edge was not cleared by the probe's true size: bad={bad} cleared={cleared}")
    n, bad = dump_check.small_targets(rd("clipped_edge.xml"), dpi, "fx.app", min_dp, probe_clickables=small)
    if len(bad) != 1:
        problems.append("a really small (40 dp) button at a scroll edge was waved through")
    n, bad = dump_check.small_targets(rd("clipped_edge.xml"), dpi, "fx.app", min_dp)
    if len(bad) != 1:
        problems.append("a short node at a scroll edge was waved through with no probe list at all")
    n, bad = dump_check.small_targets(rd("small_target.xml"), dpi, "fx.app", min_dp, probe_clickables=[dict(desc="small", w_dp=200.0, h_dp=60.0, nested=False)])
    if len(bad) != 1:
        problems.append("a short node that is NOT at a scroll edge was cleared by a probe list")
    # only the sheet that shows nothing but a picture may have no button; every other screen with no clickable node is "not captured"
    if dump_check.NO_BUTTONS_OK() != {"dialog_compare_full"}:
        problems.append(f"the no-button exemption covers {sorted(dump_check.NO_BUTTONS_OK())}, expected exactly dialog_compare_full")
    # an empty text field is listed in the dump by its hint: matched through the probe's hint, still judged by the true size
    edge = ('<hierarchy><node class="android.widget.ScrollView" package="fx.app" scrollable="true" clickable="false" bounds="[0,0][1080,2460]">'
            '<node class="android.widget.EditText" package="fx.app" text="e.g. 500" clickable="true" scrollable="false" bounds="[96,2411][984,2460]"/></node></hierarchy>')
    field = lambda h, hint="e.g. 500": [dict(desc="", text="", hint=hint, w_dp=296.0, h_dp=h, nested=False)]
    cleared = []
    n, bad = dump_check.small_targets(edge, dpi, "fx.app", min_dp, probe_clickables=field(48.0), cleared=cleared)
    if bad or len(cleared) != 1:
        problems.append(f"an empty 48 dp text field cut by the screen edge was not cleared through its hint: bad={bad} cleared={cleared}")
    n, bad = dump_check.small_targets(edge, dpi, "fx.app", min_dp, probe_clickables=field(40.0))
    if len(bad) != 1:
        problems.append("a really small (40 dp) text field at an edge was waved through by its hint")
    n, bad = dump_check.small_targets(edge, dpi, "fx.app", min_dp, probe_clickables=field(48.0, hint="other"))
    if len(bad) != 1:
        problems.append("a text field was cleared by a probe entry with a different hint")
    return problems


def workflow_problems(text):
    """The verdict step must be able to fail its job: no pipe, no '|| true', no continue-on-error, one per job."""
    problems = []
    try:  # a workflow file GitHub cannot read never runs at all (a colon in a step name did exactly that): parse it when a YAML reader is present
        import yaml
        yaml.safe_load(text)
    except ImportError:
        pass
    except Exception as e:
        problems.append(f"the workflow is not valid YAML: {str(e)[:120]}")
    steps = re.split(r"\n      - ", text)
    verdict_steps = [s for s in steps if re.search(r"run:\s*python3 -I gate/verdict\.py (controls|app)\b", s)]
    if len(verdict_steps) != 2:
        problems.append(f"expected 2 verdict steps (controls, app), found {len(verdict_steps)}")
    for s in verdict_steps:
        run_line = [l for l in s.splitlines() if "verdict.py" in l][0]
        if re.search(r"[|;&]", run_line.split("verdict.py", 1)[1]):
            problems.append(f"verdict line has a pipe or chain that can hide its exit code: {run_line.strip()}")
        if "continue-on-error" in s:
            problems.append("a verdict step has continue-on-error")
    for need in ("gate/controls_offline.py", "gate/forbidden.py --record app-static", "gate/premerge.py range", "gate/apk_check.py perms",
                 "gate/device_run.py control", "gate/device_run.py app", "gate/merge_status.py", "tools/probe.init.gradle",
                 "gate/screens_check.py static", "gate/screens_check.py apk", "api-level: 34", "gate/ci_avd.py"):
        if need not in text:
            problems.append(f"workflow no longer runs: {need}")
    return problems


def workflow_controls():
    wf = os.path.join(common.ROOT, ".github", "workflows", "gates.yml")
    text = open(wf, encoding="utf-8").read()
    problems = workflow_problems(text)
    try:
        import yaml
        yaml.safe_load(open(os.path.join(common.ROOT, ".github", "workflows", "capture-apk.yml"), encoding="utf-8"))
        if not workflow_problems(text.replace("  group: gates-", "  group: gates: ")):
            problems.append("a workflow that is not valid YAML is not caught")
    except ImportError:
        pass
    except Exception as e:
        problems.append(f"capture-apk.yml is not valid YAML: {str(e)[:120]}")
    # negative controls for this check itself
    piped = text.replace("verdict.py app", "verdict.py app | tee -a x")
    if not workflow_problems(piped):
        problems.append("a piped verdict line is not caught")
    coe = text.replace("      - name: Verdict (fails the job unless every required gate is PASS)\n", "      - name: Verdict (fails the job unless every required gate is PASS)\n        continue-on-error: true\n")
    if coe != text and not workflow_problems(coe):
        problems.append("continue-on-error on a verdict step is not caught")
    if not workflow_problems(text.replace("gate/probe_check", "x").replace("tools/probe.init.gradle", "tools/other")):
        problems.append("removing the probe injection from the workflow is not caught")
    if not workflow_problems(text.replace("gate/screens_check.py static", "gate/other.py static")):
        problems.append("removing the screen-list check from the workflow is not caught")
    if not workflow_problems(text.replace("api-level: 34", "api-level: 36")):
        problems.append("moving the emulator off the phone's Android version is not caught")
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
    for mod, attr, blind, selftest, what in (
            (device_check, "problems", lambda a, w: [], device_check.selftest, "the emulator-vs-phone comparison"),
            (probe_check, "display_problems", lambda p, dev=None: [], probe_check.selftest, "the in-app screen-size check"),
            (probe_check, "overlap_findings", lambda p: [], probe_check.selftest_overlap, "the overlap decision"),
            (probe_check, "c48", lambda p, min_dp=48: ([], [], 0), probe_check.selftest_c48, "the all-clickables 48 dp decision"),
            (screens_check, "static_problems", lambda *a: ([], set()), screens_check.selftest, "the screen-list check"),
            (screens_check, "manifest_activities", lambda x, ns: set(), screens_check.selftest, "the manifest reader of the screen-list check"),
            (screens_check, "dialog_sites", lambda root: 0, screens_check.selftest, "the dialog counter")):
        real_fn = getattr(mod, attr)
        setattr(mod, attr, blind)
        if not selftest():
            problems.append(f"{what} can be made blind and no control notices")
        setattr(mod, attr, real_fn)
    return problems

def main():
    n, p = static_controls()
    results = [common.record("ctl-static", not p, f"{n} fixture cases behave; path-escape and --json refused" if not p else "; ".join(p))]
    p = dump_controls()
    results.append(common.record("ctl-dump", not p, "40 dp target and 38 dp bar caught, 48+ dp targets pass, package filter works" if not p else "; ".join(p)))
    p = probe_check.selftest()
    results.append(common.record("ctl-probe-logic", not p, "decision logic catches clipped/off-scale/empty fixtures, passes the clean one" if not p else "; ".join(p)))
    p = device_check.selftest()
    results.append(common.record("ctl-device-logic", not p, "emulator-vs-phone comparison rejects 420 dpi, 1080x1920, API 36, wrong screenshot or no record; accepts the phone's numbers" if not p else "; ".join(p)))
    p = probe_check.selftest_overlap()
    results.append(common.record("ctl-overlap-logic", not p, "overlap logic catches overlapping clickables, a missing record and a wrong screen; passes touching neighbours" if not p else "; ".join(p)))
    p = probe_check.selftest_c48()
    results.append(common.record("ctl-c48-logic", not p, "all-clickables 48 dp logic finds the small and below-the-fold targets and lists nested ones" if not p else "; ".join(p)))
    p = screens_check.selftest()
    results.append(common.record("ctl-screens", not p, "unlisted Activity, unlisted alias and uncounted dialog caught; the control app's deliberately unlisted Activity is reported; clean case silent" if not p else "; ".join(p)))
    import merge_status
    p = merge_status.selftest()
    results.append(common.record("ctl-merge-logic", not p, "a FAIL in any parallel job wins, a missing job leaves its checks missing (FAIL), unreadable files fail" if not p else "; ".join(p)))
    import swap_check
    p = swap_check.selftest()
    results.append(common.record("ctl-swap-logic", not p, "pixel counting and the verdict catch a leftover old colour, a missing loud look, a wrong-size or missing screenshot" if not p else "; ".join(p)))
    p = premerge.selftest()
    results.append(common.record("ctl-premerge", not p, "locked-path changes caught (gate, workflow, docs, tools, .opencode, 3 gradle files), tagged and plain pass" if not p else "; ".join(p)))
    p = apk_check.selftest()
    results.append(common.record("ctl-apk", not p, "INTERNET and probe-presence decisions behave on fixtures" if not p else "; ".join(p)))
    p = workflow_controls()
    results.append(common.record("ctl-workflow", not p, "verdict steps cannot hide a failure; every gate script is still wired into the workflow" if not p else "; ".join(p)))
    p = mutation()
    results.append(common.record("ctl-mutation", not p, "every rule, threshold and list was broken on purpose and a control noticed each time" if not p else "; ".join(p)))
    sys.exit(0 if all(results) else 1)


if __name__ == "__main__":
    main()