#!/usr/bin/env python3
"""gate/apk_check.py - LEAD-OWNED. Checks built APKs.

  perms   --apk X --name N      no INTERNET permission (from `aapt2 dump permissions`)
  probe   --apk X --expect present|absent --name N
                                the lead's view probe is inside the debug APK and NOT inside the release APK
  selftest                      negative controls for both decisions
"""
import argparse
import glob
import io
import os
import subprocess
import sys
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))  # -I removes the script dir from sys.path
import common

PROBE_MARK = b"org/scanwhirl/gate/probe/"


def find_aapt2():
    roots = [os.environ.get("ANDROID_HOME"), os.environ.get("ANDROID_SDK_ROOT"), os.path.expanduser("~/Android/Sdk")]
    for r in roots:
        if r:
            c = sorted(glob.glob(os.path.join(r, "build-tools", "*", "aapt2*")))
            if c:
                return c[-1]
    common.broken("aapt2 not found (set ANDROID_HOME)")


def permissions_from_text(text):
    out = []
    for line in text.splitlines():
        line = line.strip()
        if line.startswith("uses-permission") and "name='" in line:
            out.append(line.split("name='", 1)[1].split("'", 1)[0])
    return out


def banned(perms):
    return [p for p in perms if p == "android.permission.INTERNET"]


def has_probe(apk_bytes):
    z = zipfile.ZipFile(io.BytesIO(apk_bytes))
    for n in z.namelist():
        if n.startswith("classes") and n.endswith(".dex") and PROBE_MARK in z.read(n):
            return True
    return False


def selftest():
    fx = os.path.join(common.HERE, "fixtures", "apk")
    p = []
    if not banned(permissions_from_text(open(os.path.join(fx, "perm_internet.txt"), encoding="utf-8").read())):
        p.append("INTERNET permission fixture was not caught")
    if banned(permissions_from_text(open(os.path.join(fx, "perm_clean.txt"), encoding="utf-8").read())):
        p.append("clean permission fixture wrongly flagged")

    def fake(dex_payload):
        b = io.BytesIO()
        with zipfile.ZipFile(b, "w") as z:
            z.writestr("classes.dex", dex_payload)
        return b.getvalue()

    if not has_probe(fake(b"xx Lorg/scanwhirl/gate/probe/ProbeProvider; yy")):
        p.append("APK containing the probe was not recognised")
    if has_probe(fake(b"xx Lorg/scanwhirl/app/MainActivity; yy")):
        p.append("APK without the probe was wrongly recognised as having it")
    return p


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("mode", choices=["perms", "probe", "selftest"])
    ap.add_argument("--apk")
    ap.add_argument("--expect", choices=["present", "absent"])
    ap.add_argument("--name", required=True)
    a = ap.parse_args()
    if a.mode == "selftest":
        p = selftest()
        common.record(a.name, not p, "INTERNET and probe-presence decisions behave on fixtures" if not p else "; ".join(p))
        sys.exit(1 if p else 0)
    if not a.apk or not os.path.exists(a.apk):
        common.record(a.name, False, f"APK not found: {a.apk}")
        sys.exit(1)
    if a.mode == "perms":
        r = subprocess.run([find_aapt2(), "dump", "permissions", a.apk], stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
        if r.returncode != 0:
            common.record(a.name, False, f"aapt2 failed: {r.stderr.strip()[:150]}")
            sys.exit(1)
        perms = permissions_from_text(r.stdout)
        bad = banned(perms)
        common.record(a.name, not bad, f"permissions: {perms or 'none'}" + (f" - BANNED: {bad}" if bad else ""))
        sys.exit(1 if bad else 0)
    present = has_probe(open(a.apk, "rb").read())
    ok = present == (a.expect == "present")
    common.record(a.name, ok, f"probe {'present' if present else 'absent'} in {os.path.basename(a.apk)}, expected {a.expect}")
    sys.exit(0 if ok else 1)


if __name__ == "__main__":
    main()
