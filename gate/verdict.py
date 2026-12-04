#!/usr/bin/env python3
"""gate/verdict.py - LEAD-OWNED. Turns the status files into one pass/fail for a CI job.

  python -I gate/verdict.py reset            delete old status files
  python -I gate/verdict.py controls|app     exit 1 unless EVERY required check (gate/config.json) is PASS.
A required check with no status file counts as FAIL ("did not run"): a gate that was skipped cannot pass.
"""
import glob
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))  # -I removes the script dir from sys.path
import common


def main():
    if len(sys.argv) != 2:
        common.broken("usage: verdict.py reset|controls|app")
    mode = sys.argv[1]
    if mode == "reset":
        for f in glob.glob(os.path.join(common.OUT, "*.status.json")):
            os.remove(f)
        print("status files cleared")
        return
    req = common.CFG["required_checks"].get(mode) if mode in ("controls", "app") else None
    if req is None:
        common.broken(f"unknown job '{mode}'")
    rows, fails = [], 0
    for name in req:
        p = os.path.join(common.OUT, name + ".status.json")
        if not os.path.exists(p):
            rows.append((name, "FAIL", "MISSING: the check did not run"))
            fails += 1
            continue
        d = json.load(open(p, encoding="utf-8"))
        rows.append((name, d["status"], d["detail"]))
        fails += d["status"] != "PASS"
    lines = [f"## Gate verdict: {mode}: {'PASS' if not fails else 'FAIL (%d of %d required checks)' % (fails, len(req))}", "", "| check | result | detail |", "|---|---|---|"]
    lines += [f"| {n} | {s} | {str(d).replace('|', '/')[:400]} |" for n, s, d in rows]
    report = [] if mode != "app" else common.CFG["required_checks"].get("report_only", [])
    if report:  # REPORT ONLY: shown to the owner, never counted in the pass or fail above
        lines += ["", "### Report only (not counted in the verdict above)", "", "| check | result | detail |", "|---|---|---|"]
        for name in report:
            p = os.path.join(common.OUT, name + ".status.json")
            if os.path.exists(p):
                d = json.load(open(p, encoding="utf-8"))
                detail = str(d["detail"]).replace("|", "/")[:400]
                lines.append(f"| {name} | {d['status']} (report only) | {detail} |")
            else:
                lines.append(f"| {name} | not run | the report-only check did not run |")
    text = "\n".join(lines)
    print(text)
    os.makedirs(common.OUT, exist_ok=True)
    with open(os.path.join(common.OUT, f"verdict-{mode}.md"), "w", encoding="utf-8") as fh:
        fh.write(text + "\n")
    summ = os.environ.get("GITHUB_STEP_SUMMARY")
    if summ:  # written here, not through a shell pipe: a pipe would swallow this script's exit code
        with open(summ, "a", encoding="utf-8") as fh:
            fh.write(text + "\n")
    sys.exit(1 if fails else 0)


if __name__ == "__main__":
    main()
