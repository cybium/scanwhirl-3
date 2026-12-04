#!/usr/bin/env python3
"""gate/device_check.py - LEAD-OWNED. The gate runs on the SAME screen as the owner's phone, or it fails.

device_run.py records what the CI emulator really was (wm size, wm density, Android API level, size of a real screenshot) in
work/probe/device.json. This script compares it with gate/config.json "device" (1080x2460 at 480 dpi, Android 14 = API 34).
Anything different is a FAIL, never a note: a gate that quietly tests a wider screen than the phone proves nothing.

  python -I gate/device_check.py check --file work/probe/device.json --name app-device-match
  python -I gate/device_check.py selftest --name ctl-device-logic
"""
import argparse
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))  # -I removes the script dir from sys.path
import common


def effective(raw):
    """'Physical size: 1080x1920\\nOverride size: 1080x2460' -> '1080x2460' (the override wins, as Android does). Same for density."""
    m = re.search(r"Override (?:size|density): (\S+)", raw or "")
    if m:
        return m.group(1)
    m = re.search(r"Physical (?:size|density): (\S+)", raw or "")
    return m.group(1) if m else ""


def problems(actual, want):
    out = []
    size = actual.get("size", "")
    if size != want["size"]:
        out.append(f"screen is {size or 'unknown'}, the phone is {want['size']}")
    dens = str(actual.get("density", ""))
    if dens != str(want["density"]):
        out.append(f"density is {dens or 'unknown'} dpi, the phone is {want['density']} dpi ({want['width_dp']} dp wide)")
    if actual.get("api") != want["api"]:
        out.append(f"Android API is {actual.get('api')}, the phone is API {want['api']}")
    shot = actual.get("screenshot")
    if shot != [int(x) for x in want["size"].split("x")]:
        out.append(f"a real screenshot was {shot}, the phone's frames are {want['size']}")
    return out


def selftest():
    want = common.CFG["device"]
    good = dict(size="1080x2460", density=480, api=34, screenshot=[1080, 2460])
    bad = []
    if problems(good, want):
        bad.append(f"the phone's own numbers were rejected: {problems(good, want)}")
    for label, change in (("420 dpi", dict(density=420)), ("1080x1920", dict(size="1080x1920")), ("API 36", dict(api=36)),
                          ("screenshot 1080x1920", dict(screenshot=[1080, 1920])), ("nothing recorded", dict(size="", density="", api=None, screenshot=None))):
        if not problems({**good, **change}, want):
            bad.append(f"{label} was not caught")
    if effective("Physical size: 1080x1920\nOverride size: 1080x2460\n") != "1080x2460" or effective("Physical density: 420\n") != "420":
        bad.append("wm output not read correctly")
    return bad


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("mode", choices=["check", "selftest"])
    ap.add_argument("--file")
    ap.add_argument("--name", required=True)
    a = ap.parse_args()
    if a.mode == "selftest":
        bad = selftest()
        common.record(a.name, not bad, "emulator-vs-phone comparison rejects 420 dpi, 1080x1920, API 36, wrong screenshot or no record; accepts the phone's numbers" if not bad else "; ".join(bad))
        sys.exit(1 if bad else 0)
    try:
        actual = json.load(open(a.file, encoding="utf-8"))
    except Exception as e:
        common.record(a.name, False, f"no device record: {e}")
        sys.exit(1)
    p = problems(actual, common.CFG["device"])
    d = common.CFG["device"]
    common.record(a.name, not p, ("ran on " + f"{actual.get('size')} at {actual.get('density')} dpi, API {actual.get('api')} ({actual.get('model')}), screenshot {actual.get('screenshot')}; same as the phone") if not p else "NOT THE PHONE'S SCREEN: " + "; ".join(p),
                  extra=actual)
    sys.exit(1 if p else 0)


if __name__ == "__main__":
    main()
