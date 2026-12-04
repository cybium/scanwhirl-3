#!/usr/bin/env python3
"""tools/capture.py - LEAD-OWNED. Frame capture for one milestone session. Runs on the owner's laptop (Windows, Python + Pillow,
adb from Android platform-tools). No Gradle, no emulator. The phone is an Infinix Note 30 5G (1080 x 2460) over USB debugging.

It NEVER installs an APK, never touches Play, signing or the repo: the owner installs the APK (see docs/OWNER_CAPTURE_GUIDE.md).
It changes only: the demo status bar (10:00) and the system font scale, and it puts both back when it ends.

Commands
  restore                     put the phone back (normal status bar, font scale 1.0) if a session was interrupted
  check [--demo]              READ ONLY: is exactly one phone connected, 1080x2460, 480 dpi, which Android, which font scale, which ScanWhirl
                              apps are installed (version only). Changes nothing on the phone. With --demo it also tries the 10:00 status bar and puts it back.
  session  --milestone M1 --screens tools/screens/<file>.json --package <pkg> [--apk <file.apk>] [--max-scale 1.3]
                              one session = one milestone. For each language (en, hi) and font scale (1.0, max): the owner opens each
                              screen, presses Enter, the script takes the frame, checks its size, cuts 3 tiles + 1 full frame.
                              Writes work/session-<milestone>/ with SESSION.json (device, APK SHA-256, versionCode, checks).
  session ... --simulate DIR  same, but frames come from PNG files in DIR named <screen-id>.png (no phone; used for the dry run)
  tiles    --src DIR --out DIR    cut every PNG in DIR into 3 tiles (1080x820) + a full frame + MANIFEST.json (Phase A format)
  canary   [--out work/canary]    make 7 vision-canary images (one per reviewer). Answers go to work/canary_ANSWERS.json, which the
                              reviewers never see
  publish  --session work/session-M1 --docs <ScanWhirl-Reboot>   copy tiles + canaries (NOT the answers) into the reviewer folder
"""
import argparse
import datetime
import glob
import hashlib
import json
import os
import random
import re
import shutil
import subprocess
import sys
import time

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
W, H, TILE_H = 1080, 2460, 820
DEMO = "com.android.systemui.demo"


def adb(*args, binary=False, timeout=60):
    r = subprocess.run(["adb", *args], stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=timeout)
    return r.stdout if binary else r.stdout.decode("utf-8", errors="replace").strip()


def sh(cmd):
    return adb("shell", cmd)


# ---------- phone ----------
def one_device():
    out = adb("devices")
    devs = [l.split("\t")[0] for l in out.splitlines()[1:] if l.strip().endswith("device")]
    if len(devs) != 1:
        sys.exit(f"STOP: expected exactly one phone over adb, found {len(devs)}. Plug in the phone, accept the USB-debugging prompt, unplug other devices.")
    return devs[0]


def phone_info(pkg=None):
    info = dict(serial=one_device(), model=sh("getprop ro.product.model"), android=sh("getprop ro.build.version.release"),
                sdk=sh("getprop ro.build.version.sdk"), wm_size=sh("wm size"), wm_density=sh("wm density"),
                font_scale=sh("settings get system font_scale"), language=sh("getprop persist.sys.locale") or sh("getprop ro.product.locale"))
    if pkg:
        d = sh(f"dumpsys package {pkg}")
        m = re.search(r"versionCode=(\d+)", d)
        t = re.search(r"lastUpdateTime=([^\r\n]+)", d)
        info["package"] = pkg
        info["installed_versionCode"] = m.group(1) if m else None
        info["installed_lastUpdateTime"] = t.group(1).strip() if t else None
    return info


def demo_on():
    sh("settings put global sysui_demo_allowed 1")
    for a in ("-e command enter", "-e command clock -e hhmm 1000", "-e command battery -e level 100 -e plugged false",
              "-e command network -e wifi show -e level 4 -e fully true", "-e command network -e mobile show -e datatype none -e level 4 -e fully true",
              "-e command notifications -e visible false"):
        sh(f"am broadcast -a {DEMO} {a}")


def demo_off():
    sh(f"am broadcast -a {DEMO} -e command exit")


def clock_verified():
    """The demo clock should read 10:00. The dump of the status bar normally exposes it; if it does not, we say 'not verified'."""
    sh("uiautomator dump /sdcard/cap_dump.xml")
    x = adb("exec-out", "cat", "/sdcard/cap_dump.xml", binary=True).decode("utf-8", errors="replace")
    return bool(re.search(r'package="com\.android\.systemui"[^>]*text="10:00"|text="10:00"[^>]*package="com\.android\.systemui"', x))


def grab():
    return adb("exec-out", "screencap", "-p", binary=True)


# ---------- tiles ----------
def cut(png_path, out_dir, fid):
    im = Image.open(png_path).convert("RGB")
    w, h = im.size
    os.makedirs(os.path.join(out_dir, fid), exist_ok=True)
    full = f"{fid}_full.png"
    im.save(os.path.join(out_dir, fid, full))
    tiles = []
    for i, y in enumerate(range(0, h, TILE_H), start=1):
        y2 = min(y + TILE_H, h)
        fn = f"{fid}_t{i}.png"
        im.crop((0, y, w, y2)).save(os.path.join(out_dir, fid, fn))
        tiles.append({"file": fn, "y0": y, "y1": y2})
    return {"source": os.path.basename(png_path), "size": [w, h], "full": full, "tiles": tiles}


def cmd_tiles(src, out):
    man = {}
    for p in sorted(glob.glob(os.path.join(src, "*.png"))):
        fid = os.path.splitext(os.path.basename(p))[0]
        man[fid] = cut(p, out, fid)
    json.dump(man, open(os.path.join(out, "MANIFEST.json"), "w"), indent=1)
    sizes = {tuple(v["size"]) for v in man.values()}
    print(f"{len(man)} frames, {sum(len(v['tiles']) for v in man.values())} tiles, sizes {sizes}")
    return man


# ---------- canary ----------
def _font(sz):
    for f in (r"C:\Windows\Fonts\segoeui.ttf", r"C:\Windows\Fonts\arial.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"):
        if os.path.exists(f):
            return ImageFont.truetype(f, sz)
    return ImageFont.load_default()


def cmd_canary(out):
    rng = random.SystemRandom()
    alpha = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
    labels = [("Compress to under 200 KB", 330), ("Export signed PDF copy", 300), ("Reduce photo to 50 KB", 290), ("Add stamp to every page", 310),
              ("Share as single image", 280), ("Merge selected documents", 330), ("Unlock protected file", 270)]
    secrets = {}
    for n in range(1, 8):
        code = "SW-" + "".join(rng.choice(alpha) for _ in range(4)) + "-" + str(rng.randint(1000, 9999))
        text, bw = labels[n - 1]
        squares = rng.randint(3, 9)
        img = Image.new("RGB", (1080, 820), (244, 246, 248))
        dr = ImageDraw.Draw(img)
        dr.text((40, 40), "VISION CANARY", font=_font(30), fill=(90, 90, 90))
        dr.rounded_rectangle((40, 110, 1040, 330), radius=24, fill=(255, 255, 255), outline=(0, 120, 150), width=4)
        dr.text((70, 130), "code:", font=_font(32), fill=(90, 90, 90))
        dr.text((70, 190), code, font=_font(84), fill=(10, 10, 10))
        f = _font(36)
        btn = Image.new("RGB", (bw, 96), (0, 120, 150))
        ImageDraw.Draw(btn).text((24, 26), text, font=f, fill=(255, 255, 255))  # overflows -> clipped by the canvas edge
        img.paste(btn, (40, 400))
        dr.text((40 + bw + 30, 430), "<- button label (clipped at right edge)", font=_font(28), fill=(90, 90, 90))
        x = 40
        cols = [(210, 30, 30)] * squares + [(30, 90, 210)] * 4 + [(30, 160, 60)] * 3
        rng.shuffle(cols)
        for c in cols:
            dr.rectangle((x, 560, x + 56, 616), fill=c)
            x += 76
        dr.text((40, 650), "count the RED squares", font=_font(28), fill=(90, 90, 90))
        dr.text((40, 740), "tiny line: 11px reference text 0123456789", font=_font(16), fill=(60, 60, 60))
        d = os.path.join(out, f"R{n}")
        os.makedirs(d, exist_ok=True)
        img.save(os.path.join(d, "canary.png"))
        vis = ""
        for k in range(1, len(text) + 1):
            if 24 + f.getlength(text[:k]) <= bw:
                vis = text[:k]
        secrets[f"R{n}"] = {"code": code, "full_label": text, "max_visible_prefix": vis, "red_squares": squares}
    ans = os.path.join(os.path.dirname(os.path.abspath(out)), "canary_ANSWERS.json")
    json.dump(secrets, open(ans, "w"), indent=1)
    print(f"7 canaries in {out}; answers (reviewers must never see) in {ans}")


# ---------- session ----------
def sha256(path):
    h = hashlib.sha256()
    with open(path, "rb") as fh:
        for b in iter(lambda: fh.read(1 << 20), b""):
            h.update(b)
    return h.hexdigest()


def cmd_session(a):
    screens = json.load(open(a.screens, encoding="utf-8"))["screens"]
    out = os.path.join(ROOT, "work", f"session-{a.milestone}")
    if os.path.exists(out):
        sys.exit(f"STOP: {out} already exists. One session per milestone: move or delete it yourself if you really want to start again.")
    frames = os.path.join(out, "frames")
    tiles = os.path.join(out, "tiles")
    os.makedirs(frames)
    sim = a.simulate
    man = dict(milestone=a.milestone, started=datetime.datetime.now().isoformat(timespec="seconds"), screens_file=a.screens, simulated=bool(sim),
               apk=None, checks=[], frames=[], valid=True)
    if a.apk:
        man["apk"] = dict(file=os.path.basename(a.apk), sha256=sha256(a.apk), bytes=os.path.getsize(a.apk))
    scales = ["1.0", a.max_scale]
    langs = a.langs.split(",")
    original_scale = None
    if not sim:
        man["phone_start"] = phone_info(a.package)
        if "1080x2460" not in man["phone_start"]["wm_size"]:
            sys.exit(f"STOP: phone screen is not 1080x2460: {man['phone_start']['wm_size']}")
        original_scale = sh("settings get system font_scale")
        demo_on()
        time.sleep(2)
        man["demo_clock_10_00_verified"] = clock_verified()
        if not man["demo_clock_10_00_verified"]:
            man["checks"].append("WARNING: could not verify the 10:00 demo clock from the screen dump; look at the first frame yourself")
    try:
        for lang in langs:
            if not sim:
                input(f"\nSet the PHONE LANGUAGE to '{lang}' (Settings > System > Languages), then press Enter. ")
            for scale in scales:
                if not sim:
                    sh(f"settings put system font_scale {scale}")
                    time.sleep(1)
                for s in screens:
                    fid = f"{a.milestone}_{s['id']}_{lang}_{scale}"
                    path = os.path.join(frames, fid + ".png")
                    if sim:
                        src = os.path.join(sim, s["id"] + ".png")
                        if not os.path.exists(src):
                            man["checks"].append(f"MISSING simulated frame {src}")
                            man["valid"] = False
                            continue
                        shutil.copy(src, path)
                    else:
                        input(f"[{lang} / font {scale}] Open: {s['instruction']}  Then press Enter. ")
                        open(path, "wb").write(grab())
                    size = Image.open(path).size
                    ok = size == (W, H)
                    if not ok:
                        man["valid"] = False
                        man["checks"].append(f"BAD SIZE {fid}: {size}, wanted {(W, H)}")
                    man["frames"].append(dict(id=fid, screen=s["id"], lang=lang, font_scale=scale, size=list(size), size_ok=ok, sha256=sha256(path)))
        if not sim:
            end = phone_info(a.package)
            man["phone_end"] = end
            if end.get("installed_versionCode") != man["phone_start"].get("installed_versionCode") or end.get("installed_lastUpdateTime") != man["phone_start"].get("installed_lastUpdateTime"):
                man["valid"] = False
                man["checks"].append("INVALID SESSION: the installed app changed during the session (mixed builds)")
    finally:
        if not sim:
            sh(f"settings put system font_scale {original_scale if original_scale not in ('', 'null') else '1.0'}")
            demo_off()
    cmd_tiles(frames, tiles)
    man["finished"] = datetime.datetime.now().isoformat(timespec="seconds")
    json.dump(man, open(os.path.join(out, "SESSION.json"), "w"), indent=1)
    print(f"session {'VALID' if man['valid'] else 'INVALID'}: {len(man['frames'])} frames, folder {out}")
    for c in man["checks"]:
        print("  " + c)


def cmd_restore():
    one_device()
    demo_off()
    sh("settings put system font_scale 1.0")
    print("status bar and font scale restored (font scale 1.0). If you normally use another size, set it again in Settings.")


def cmd_check(demo=False):
    """Read only: getprop, wm size/density, settings get, pm list, dumpsys package. Nothing is written to the phone unless --demo is given."""
    info = phone_info()
    for k, v in info.items():
        print(f"{k}: {v}")
    ok = "1080x2460" in info["wm_size"]
    print("screen 1080x2460:", "OK" if ok else "NO - captures would be rejected")
    print("density 480 dpi (360 dp wide):", "OK" if "480" in info["wm_density"].replace("Physical density", "").replace("Override density", "") else "NO - differs from the CI emulator, tell the lead")
    pkgs = sorted(l.split(":", 1)[1] for l in sh("pm list packages scanwhirl").splitlines() if l.startswith("package:"))
    print("ScanWhirl packages installed:", pkgs or "none")
    for p in pkgs:
        d = sh(f"dumpsys package {p}")
        vc = re.search(r"versionCode=(\d+)", d)
        vn = re.search(r"versionName=(\S+)", d)
        ins = re.search(r"installerPackageName=(\S+)", d) or re.search(r"installer=(\S+)", d)
        print(f"  {p}: versionCode={vc.group(1) if vc else None} versionName={vn.group(1) if vn else None} installer={ins.group(1) if ins else None}")
    if demo:
        demo_on()
        time.sleep(2)
        print("demo clock 10:00 seen in the screen dump:", clock_verified())
        demo_off()
    else:
        print("status bar test not run (read-only check). Use: check --demo")


def cmd_publish(session, docs):
    dst = os.path.join(docs, "work")
    for sub, src in (("tiles", os.path.join(session, "tiles")), ("canary", os.path.join(ROOT, "work", "canary"))):
        d = os.path.join(dst, sub)
        if os.path.exists(d):
            shutil.rmtree(d)
        shutil.copytree(src, d)
    print(f"copied tiles and canaries to {dst} (the answers file stays in {os.path.join(ROOT, 'work')})")


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = ap.add_subparsers(dest="cmd", required=True)
    chk = sub.add_parser("check")
    chk.add_argument("--demo", action="store_true")
    sub.add_parser("restore")
    s = sub.add_parser("session")
    s.add_argument("--milestone", required=True)
    s.add_argument("--screens", required=True)
    s.add_argument("--package", default="com.scanwhirl.app.v3test")
    s.add_argument("--apk")
    s.add_argument("--max-scale", default="1.3", help="the largest font scale this phone offers in Settings (Infinix: check Settings > Display > Font size)")
    s.add_argument("--langs", default="en,hi")
    s.add_argument("--simulate")
    t = sub.add_parser("tiles")
    t.add_argument("--src", required=True)
    t.add_argument("--out", required=True)
    c = sub.add_parser("canary")
    c.add_argument("--out", default=os.path.join(ROOT, "work", "canary"))
    p = sub.add_parser("publish")
    p.add_argument("--session", required=True)
    p.add_argument("--docs", required=True)
    a = ap.parse_args()
    if a.cmd == "check":
        cmd_check(demo=a.demo)
    elif a.cmd == "restore":
        cmd_restore()
    elif a.cmd == "session":
        cmd_session(a)
    elif a.cmd == "tiles":
        cmd_tiles(a.src, a.out)
    elif a.cmd == "canary":
        cmd_canary(a.out)
    else:
        cmd_publish(a.session, a.docs)


if __name__ == "__main__":
    main()
