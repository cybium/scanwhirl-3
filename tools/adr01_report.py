#!/usr/bin/env python3
"""LEAD-OWNED (ADR-01). Builds the measurement summary from CI outputs. Prints markdown to stdout."""
import json, os, re, sys, glob, zipfile
import xml.etree.ElementTree as ET

def apk_info(path):
    if not os.path.exists(path):
        return None
    z = zipfile.ZipFile(path)
    dex = sum(i.file_size for i in z.infolist() if re.match(r"classes\d*\.dex$", i.filename))
    res = sum(i.file_size for i in z.infolist() if i.filename.startswith("res/") or i.filename == "resources.arsc")
    return dict(apk_bytes=os.path.getsize(path), dex_bytes=dex, res_bytes=res, entries=len(z.infolist()))

def kb(n): return f"{n/1024:,.0f} KB"

def dump_targets(xml_path, density):
    """clickable nodes smaller than 48 dp, from a uiautomator dump (visible nodes only)."""
    try:
        root = ET.parse(xml_path).getroot()
    except Exception as e:
        return None
    px = density / 160.0
    n = small = 0
    bad = []
    for el in root.iter("node"):
        if el.get("clickable") != "true" and el.get("long-clickable") != "true":
            continue
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", el.get("bounds", ""))
        if not m:
            continue
        x0, y0, x1, y1 = map(int, m.groups())
        w, h = (x1 - x0) / px, (y1 - y0) / px
        n += 1
        if w < 47.5 or h < 47.5:
            small += 1
            bad.append((el.get("text") or el.get("content-desc") or el.get("class"), round(w), round(h)))
    return dict(clickable=n, under_48dp=small, examples=bad[:5])

def main():
    out = []
    kv = {}
    if os.path.exists("measure.txt"):
        for l in open("measure.txt"):
            if "=" in l:
                k, v = l.strip().split("=", 1); kv[k] = v
    out.append("## ADR-01 measurement")
    out.append(f"commit `{os.environ.get('GITHUB_SHA','?')[:8]}` branch `{os.environ.get('GITHUB_REF_NAME','?')}`  (cold Gradle cache, ubuntu-latest)")
    out.append("")
    out.append("| item | value |")
    out.append("|---|---|")
    for k in ("debug_build_s", "release_build_s"):
        if k in kv: out.append(f"| {k} | {kv[k]} |")
    dbg = apk_info("app/build/outputs/apk/debug/app-debug.apk")
    rel = apk_info("app/build/outputs/apk/release/app-release-unsigned.apk")
    for name, i in (("debug APK", dbg), ("release APK (R8, unsigned)", rel)):
        if i:
            out.append(f"| {name} | {kb(i['apk_bytes'])} (dex {kb(i['dex_bytes'])}, res {kb(i['res_bytes'])}, {i['entries']} entries) |")
        else:
            out.append(f"| {name} | NOT PRODUCED |")
    if os.path.exists("forbidden.json"):
        f = json.load(open("forbidden.json"))
        out.append(f"| forbidden-pattern scan (whole app/src) | {len(f['violations'])} violations in {f['files']} files: {f['by_rule']} |")
    # Device part
    if os.path.exists("evidence/device_status.txt"):
        out.append(f"| device run | {open('evidence/device_status.txt').read().strip()} |")
        density = 420
        if os.path.exists("evidence/wm.txt"):
            m = re.search(r"Physical density:\s*(\d+)", open("evidence/wm.txt").read())
            if m: density = int(m.group(1))
        out.append(f"| emulator density | {density} dpi |")
        for sc in ("1.0", "2.0"):
            t = dump_targets(f"evidence/dump_{sc}.xml", density)
            lg = open(f"evidence/log_{sc}.txt", errors="replace").read() if os.path.exists(f"evidence/log_{sc}.txt") else ""
            sw = re.findall(r"SW_(?:CLIP|TARGET)[^\n]*", lg)
            err = "AndroidRuntime" in lg
            out.append(f"| font scale {sc}: UI-dump clickables | {t if t else 'no dump'} |")
            out.append(f"| font scale {sc}: app self-report | {' ; '.join(sw[-3:]) if sw else 'none'}{'  CRASH' if err else ''} |")
    print("\n".join(out))

main()
