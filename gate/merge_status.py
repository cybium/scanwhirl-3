#!/usr/bin/env python3
"""gate/merge_status.py - LEAD-OWNED. The app gates run in parallel CI jobs (font 1.0, font 2.0, the loud look, the build). Each job leaves
status files (<check>.status.json) in its artifact. This joins them into work/gate-out/ so gate/verdict.py can judge ONE verdict.
A check that appears in several jobs (for example the emulator-matches-phone check) is PASS only if it passed EVERYWHERE: a FAIL always wins.
A required check that no job produced is still FAIL ("did not run") in verdict.py, so a job that died or was cancelled cannot pass.

  python -I gate/merge_status.py DIR [DIR ...]     DIR = a downloaded artifact folder (it holds gate-out/*.status.json)
  python -I gate/merge_status.py --selftest
"""
import glob
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))  # -I removes the script dir from sys.path
import common


def merge(dirs, out_dir):
    """Returns {name: (status, detail)}; writes each into out_dir as <name>.status.json."""
    seen = {}
    for d in dirs:
        label = os.path.basename(os.path.normpath(d))
        # an artifact made from several folders keeps "gate-out/"; one made from the single folder work/gate-out/ holds the files directly
        for p in sorted(glob.glob(os.path.join(d, "gate-out", "*.status.json")) + glob.glob(os.path.join(d, "*.status.json"))):
            try:
                rec = json.load(open(p, encoding="utf-8"))
            except Exception:
                rec = dict(name=os.path.basename(p)[:-len(".status.json")], status="FAIL", detail="unreadable status file")
            name = os.path.basename(p)[:-len(".status.json")]
            seen.setdefault(name, []).append((label, rec.get("status", "FAIL"), str(rec.get("detail", ""))))
    merged = {}
    os.makedirs(out_dir, exist_ok=True)
    for name, rows in seen.items():
        fails = [r for r in rows if r[1] != "PASS"]
        if fails:
            status, detail = "FAIL", "; ".join(f"[{l}] {d}" for l, s, d in fails)[:600]
        else:
            status, detail = "PASS", rows[0][2] + (f" (same result in {len(rows)} jobs)" if len(rows) > 1 else "")
        merged[name] = (status, detail)
        with open(os.path.join(out_dir, name + ".status.json"), "w", encoding="utf-8") as fh:
            json.dump(dict(name=name, status=status, detail=detail), fh)
    return merged


def selftest():
    import tempfile
    bad = []
    with tempfile.TemporaryDirectory() as tmp:
        def job(name, **checks):
            g = os.path.join(tmp, name, "gate-out")
            os.makedirs(g)
            for k, (s, d) in checks.items():
                json.dump(dict(name=k, status=s, detail=d), open(os.path.join(g, k + ".status.json"), "w"))
            return os.path.join(tmp, name)
        flat = os.path.join(tmp, "flat")  # the single-folder artifact layout
        os.makedirs(flat)
        json.dump(dict(name="flatcheck", status="PASS", detail="ok"), open(os.path.join(flat, "flatcheck.status.json"), "w"))
        if merge([flat], os.path.join(tmp, "outflat")).get("flatcheck", ("",))[0] != "PASS":
            bad.append("the single-folder artifact layout (files directly in the folder) was not read")
        a = job("a", **{"x": ("PASS", "ok"), "same": ("PASS", "ok")})
        b = job("b", **{"y": ("FAIL", "broken"), "same": ("FAIL", "other job failed it")})
        c = job("c", **{"same": ("PASS", "ok")})
        m = merge([a, b, c], os.path.join(tmp, "out"))
        if m.get("x", ("",))[0] != "PASS" or m.get("y", ("",))[0] != "FAIL":
            bad.append(f"separate checks wrong: {m}")
        if m.get("same", ("",))[0] != "FAIL":
            bad.append("a FAIL in one job did not win over PASS in the others")
        m2 = merge([a, c], os.path.join(tmp, "out2"))
        if m2.get("same", ("",))[0] != "PASS":
            bad.append("two PASS results did not stay PASS")
        if merge([os.path.join(tmp, "does-not-exist")], os.path.join(tmp, "out3")) != {}:
            bad.append("a missing job folder produced a result (it must produce nothing, so verdict.py counts its checks as FAIL)")
        open(os.path.join(tmp, "a", "gate-out", "z.status.json"), "w").write("{not json")
        if merge([a], os.path.join(tmp, "out4")).get("z", ("",))[0] != "FAIL":
            bad.append("an unreadable status file did not count as FAIL")
    return bad


def main():
    if sys.argv[1:] == ["--selftest"]:
        bad = selftest()
        common.record("ctl-merge-logic", not bad, "a FAIL in any parallel job wins, a missing job leaves its checks missing (FAIL), unreadable files fail" if not bad else "; ".join(bad))
        sys.exit(1 if bad else 0)
    if len(sys.argv) < 2:
        common.broken("usage: merge_status.py DIR [DIR ...] | --selftest")
    m = merge(sys.argv[1:], common.OUT)
    print(f"merged {len(m)} checks from {len(sys.argv) - 1} job folders: {sum(1 for s, _ in m.values() if s == 'PASS')} PASS, {sum(1 for s, _ in m.values() if s != 'PASS')} FAIL")


if __name__ == "__main__":
    main()
