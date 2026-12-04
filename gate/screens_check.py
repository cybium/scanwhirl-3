#!/usr/bin/env python3
"""gate/screens_check.py - LEAD-OWNED. Coverage: no screen, dialog or sheet may exist that the device run does not open.

  static   --name N     every <activity> in app/src/*/AndroidManifest.xml is in gate/screens.json, and the number of dialog-creating
                        calls in app/src equals "dialog_sites_total" (a new dialog needs a new entry, written by the lead)
  apk      --apk X --name N   same for the MERGED manifest inside the built debug APK (catches Activities that come from libraries)
  opened   --scale S --name N every probed screen of the list was opened at that font scale and the probe answered
  control  --name N     the negative-control app has an Activity that is NOT listed on purpose: this check must report exactly that one
  selftest --name N     fixtures: unlisted activity, activity-alias, extra dialog, apk text, a clean case
"""
import argparse
import glob
import json
import os
import re
import subprocess
import sys
import xml.etree.ElementTree as ET

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))  # -I removes the script dir from sys.path
import common

ANDROID = "{http://schemas.android.com/apk/res/android}"
DIALOG_RE = re.compile(
    r"new\s+(?:android\.app\.)?(?:AlertDialog\.Builder|AlertDialog|ProgressDialog|Dialog|DatePickerDialog|TimePickerDialog|BottomSheetDialog|PopupWindow|PopupMenu|ListPopupWindow)\s*\("
    r"|\b(?:AlertDialog|ModalBottomSheet|BasicAlertDialog|DatePickerDialog|TimePickerDialog|DropdownMenu|Popup|Dialog)\s*\(")


def screens():
    return json.load(open(os.path.join(common.HERE, "screens.json"), encoding="utf-8"))


def listed_activities(section):
    return set(section["activities"])


def probed_ids(section):
    return [s["id"] for c in section.get("chains", []) for s in c["screens"]]


def manifest_activities(xml_text, namespace):
    """Fully-qualified names of every <activity> and <activity-alias> in one manifest."""
    root = ET.fromstring(xml_text)
    out = set()
    for el in root.iter():
        if el.tag in ("activity", "activity-alias"):
            n = el.get(ANDROID + "name") or ""
            if n.startswith("."):
                n = namespace + n
            elif n and "." not in n:
                n = namespace + "." + n
            if n:
                out.add(n)
    return out


def apk_activities(xmltree_text):
    """Names from `aapt2 dump xmltree --file AndroidManifest.xml x.apk`."""
    out = set()
    pending = False
    for line in xmltree_text.splitlines():
        s = line.strip()
        if s.startswith("E: "):
            pending = s.startswith("E: activity ") or s.startswith("E: activity-alias ")
        elif pending and s.startswith("A: ") and ":name(" in s:
            m = re.search(r'="([^"]+)"', s)
            if m:
                out.add(m.group(1))
            pending = False
    return out


def dialog_sites(src_root):
    n = 0
    for ext in ("*.java", "*.kt"):
        for f in glob.glob(os.path.join(src_root, "**", ext), recursive=True):
            text = open(f, encoding="utf-8", errors="replace").read()
            n += len(DIALOG_RE.findall(re.sub(r"//[^\n]*", "", text)))
    return n


def namespace_of(gradle_path):
    m = re.search(r"namespace\s*=?\s*['\"]([^'\"]+)['\"]", open(gradle_path, encoding="utf-8").read())
    if not m:
        common.broken(f"no namespace in {gradle_path}")
    return m.group(1)


def static_problems(manifests, namespace, listed, src_root, dialog_total):
    p = []
    found = set()
    for m in manifests:
        found |= manifest_activities(open(m, encoding="utf-8").read(), namespace)
    for a in sorted(found - listed):
        p.append(f"Activity {a} is in a manifest but not in gate/screens.json: no gate would ever open it")
    sites = dialog_sites(src_root)
    if sites != dialog_total:
        p.append(f"app code creates {sites} dialogs/sheets/popups, gate/screens.json counts {dialog_total}: register the new one (lead) so the device run opens it")
    return p, found


def app_static(name):
    s = screens()["app"]
    ns = namespace_of(os.path.join(common.ROOT, "app", "build.gradle"))
    mans = sorted(glob.glob(os.path.join(common.ROOT, "app", "src", "*", "AndroidManifest.xml")))
    p, found = static_problems(mans, ns, listed_activities(s), os.path.join(common.ROOT, "app", "src"), s["dialog_sites_total"])
    ok = not p
    common.record(name, ok, f"{len(found)} Activity listed and covered; {s['dialog_sites_total']} dialog sites counted; {len(probed_ids(s))} screens/dialogs to open; {len(s.get('not_probed', []))} kinds not probeable (named in screens.json)" if ok else "; ".join(p))
    return ok


def app_apk(apk, name):
    from apk_check import find_aapt2
    s = screens()["app"]
    r = subprocess.run([find_aapt2(), "dump", "xmltree", "--file", "AndroidManifest.xml", apk], stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True, timeout=120)
    found = apk_activities(r.stdout)
    if not found:
        common.record(name, False, "could not read any Activity from the built APK's manifest (aapt2 output not understood): " + (r.stderr or r.stdout)[:200].replace("\n", " "))
        return False
    missing = sorted(found - listed_activities(s))
    ok = not missing
    common.record(name, ok, f"built APK declares {len(found)} Activity, all listed" if ok else "built APK has Activity not in gate/screens.json: " + ", ".join(missing))
    return ok


def opened(scale, name):
    s = screens()["app"]
    bad, n = [], 0
    for sid in probed_ids(s):
        n += 1
        p = os.path.join(common.ROOT, "work", "screens", f"{sid}_{scale}.open.json")
        if not os.path.exists(p):
            bad.append(f"{sid}: never attempted")
            continue
        d = json.load(open(p, encoding="utf-8"))
        if not d.get("ok"):
            bad.append(f"{sid}: {d.get('reason', 'failed')}")
    ok = not bad
    nope = ", ".join(x["id"] for x in s.get("not_probed", []))
    common.record(name, ok, f"all {n} listed screens and dialogs opened at font scale {scale} and the probe answered (not probeable, said openly: {nope})" if ok else f"{len(bad)} of {n} listed screens could not be opened: " + "; ".join(bad[:6]))
    return ok


def control_check(name):
    s = screens()["control"]
    ns = namespace_of(os.path.join(common.ROOT, "gate", "control", "app", "build.gradle"))
    mans = [os.path.join(common.ROOT, "gate", "control", "app", "src", "main", "AndroidManifest.xml")]
    p, _found = static_problems(mans, ns, listed_activities(s), os.path.join(common.ROOT, "gate", "control", "app", "src"), s["dialog_sites_total"])
    want = s["expected_unlisted"]
    caught = [a for a in want if any(a in x for x in p)]
    extra = [x for x in p if not any(a in x for a in want)]
    ok = caught == want and not extra
    return ok, ("the unlisted control Activity was reported and nothing else was" if ok else f"control not met: expected {want} reported, caught {caught}; other problems {extra}")


def selftest():
    bad = []
    fx = os.path.join(common.HERE, "fixtures", "screens")
    rd = lambda n: open(os.path.join(fx, n), encoding="utf-8").read()
    ns = "org.fx"
    if manifest_activities(rd("manifest_two.xml"), ns) != {"org.fx.A", "org.fx.B", "org.other.C", "org.fx.Alias"}:
        bad.append(f"manifest names read wrongly: {manifest_activities(rd('manifest_two.xml'), ns)}")
    if apk_activities(rd("xmltree.txt")) != {"org.fx.A", "org.fx.B"}:
        bad.append(f"aapt2 text read wrongly: {apk_activities(rd('xmltree.txt'))}")
    listed = {"org.fx.A", "org.fx.B", "org.other.C", "org.fx.Alias"}
    src = os.path.join(fx, "src_two_dialogs")
    p, _ = static_problems([os.path.join(fx, "manifest_two.xml")], ns, listed, src, 2)
    if p:
        bad.append(f"clean case wrongly flagged: {p}")
    p, _ = static_problems([os.path.join(fx, "manifest_two.xml")], ns, listed - {"org.fx.B"}, src, 2)
    if not any("org.fx.B" in x for x in p):
        bad.append("an Activity missing from the list was not caught")
    p, _ = static_problems([os.path.join(fx, "manifest_two.xml")], ns, listed - {"org.fx.Alias"}, src, 2)
    if not any("org.fx.Alias" in x for x in p):
        bad.append("an activity-alias missing from the list was not caught")
    p, _ = static_problems([os.path.join(fx, "manifest_two.xml")], ns, listed, src, 1)
    if not any("dialogs" in x for x in p):
        bad.append("a dialog that is not counted was not caught")
    if dialog_sites(src) != 2:
        bad.append(f"dialog counter says {dialog_sites(src)} for a fixture with 2")
    ok, detail = control_check("x")
    if not ok:
        bad.append(detail)
    return bad


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("mode", choices=["static", "apk", "opened", "control", "selftest"])
    ap.add_argument("--apk")
    ap.add_argument("--scale")
    ap.add_argument("--name", required=True)
    a = ap.parse_args()
    if a.mode == "static":
        ok = app_static(a.name)
    elif a.mode == "apk":
        ok = app_apk(a.apk, a.name)
    elif a.mode == "opened":
        ok = opened(a.scale, a.name)
    elif a.mode == "control":
        ok, detail = control_check(a.name)
        common.record(a.name, ok, detail)
    else:
        bad = selftest()
        ok = not bad
        common.record(a.name, ok, "screen-list check: unlisted Activity, unlisted alias, uncounted dialog caught; the control Activity is reported; clean case silent" if ok else "; ".join(bad))
    sys.exit(0 if ok else 1)


if __name__ == "__main__":
    main()
