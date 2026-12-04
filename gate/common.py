"""gate/common.py - LEAD-OWNED helpers shared by the gate scripts.

Every check writes one small status file to work/gate-out/<name>.status.json. gate/verdict.py reads them and fails
if a REQUIRED check (gate/config.json "required_checks") is missing or not PASS. A gate that did not run is a failure.
"""
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
OUT = os.path.join(ROOT, "work", "gate-out")
CFG = json.load(open(os.path.join(HERE, "config.json"), encoding="utf-8"))


def record(name, ok, detail, extra=None):
    """Write the status file and print one line. ok is True/False."""
    os.makedirs(OUT, exist_ok=True)
    d = {"name": name, "status": "PASS" if ok else "FAIL", "detail": detail}
    if extra is not None:
        d["extra"] = extra
    with open(os.path.join(OUT, name + ".status.json"), "w", encoding="utf-8") as fh:
        json.dump(d, fh, indent=1)
    print(f"[{d['status']}] {name}: {detail}")
    return ok


def broken(msg):
    print(f"GATE BROKEN: {msg}", file=sys.stderr)
    sys.exit(2)
