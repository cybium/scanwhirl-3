#!/usr/bin/env python3
"""gate/premerge.py - LEAD-OWNED pre-merge diff check.

The builder may edit app/ and, by permission, build.gradle / settings.gradle / gradle.properties. Those files can weaken
lint, minify or signing, so any change to a LOCKED path (gate/config.json "locked_paths") blocks the merge until the lead
has reviewed it.

  worktree        what changed in the working tree since HEAD (run by the lead BEFORE committing builder output)
  range [BASE]    every commit in BASE..HEAD (default origin/main). A commit that touches a locked path must carry the
                  tag "[lead]" in its message, meaning the lead wrote or reviewed that change. Builder output is committed
                  WITHOUT the tag, so a locked-path change by the builder fails closed.
  selftest        negative controls against a throw-away git repo

Exit 0 = nothing locked touched, 1 = locked path touched, 2 = gate broken.
WATCH paths (manifest, proguard, debug source set, new *Tokens* files, key files) are listed and need a lead look but
do not fail the check by themselves.
"""
import argparse
import fnmatch
import os
import subprocess
import sys
import tempfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))  # -I removes the script dir from sys.path
import common

LOCKED = common.CFG["locked_paths"]
WATCH = common.CFG["watch_paths"]
NEW_GLOBS = common.CFG["watch_new_file_globs"]
TAG = common.CFG["lead_tag"]


def norm(p):
    return p.replace("\\", "/").strip().strip('"')


def hit(path, patterns):
    path = norm(path)
    for pat in patterns:
        if pat.endswith("/"):
            if path.startswith(pat):
                return pat
        elif "*" in pat:
            if fnmatch.fnmatch(path, pat):
                return pat
        elif path == pat:
            return pat
    return None


def classify(changes):
    """changes: list of (status, path). Returns (locked, watch) lists of (path, why)."""
    locked, watch = [], []
    for st, p in changes:
        h = hit(p, LOCKED)
        if h:
            locked.append((p, h))
            continue
        h = hit(p, WATCH)
        if h:
            watch.append((p, h))
        elif st.startswith("A") or st == "??":
            base = os.path.basename(norm(p))
            for g in NEW_GLOBS:
                if fnmatch.fnmatch(base, g):
                    watch.append((p, f"new file matching {g}"))
                    break
    return locked, watch


def git(args, cwd):
    r = subprocess.run(["git", *args], cwd=cwd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True, encoding="utf-8", errors="replace")
    if r.returncode != 0:
        common.broken(f"git {' '.join(args)} failed: {r.stderr.strip()[:200]}")
    return r.stdout


def worktree_changes(cwd):
    out = git(["status", "--porcelain=v1", "-uall"], cwd)
    ch = []
    for line in out.splitlines():
        st, rest = line[:2].strip(), line[3:]
        if " -> " in rest:
            a, b = rest.split(" -> ", 1)
            ch += [("D", a), ("A", b)]
        else:
            ch.append((st or "M", rest))
    return ch


def range_report(cwd, base):
    shas = git(["log", "--format=%H", f"{base}..HEAD"], cwd).split()
    bad, watch = [], []
    for sha in shas:
        msg = git(["log", "-1", "--format=%B", sha], cwd)
        files = git(["diff-tree", "--no-commit-id", "--name-status", "-r", "--root", sha], cwd)
        ch = []
        for line in files.splitlines():
            parts = line.split("\t")
            if len(parts) >= 2:
                ch += [(parts[0], x) for x in parts[1:]]
        locked, w = classify(ch)
        tagged = TAG in msg
        if locked and not tagged:
            bad.append((sha[:8], msg.strip().splitlines()[0][:70] if msg.strip() else "", locked))
        watch += [(sha[:8], p, why) for p, why in w]
    return len(shas), bad, watch


def selftest():
    """Negative controls: each line says what must happen."""
    problems = []
    with tempfile.TemporaryDirectory() as d:
        def g(*a):
            return subprocess.run(["git", "-c", "user.name=t", "-c", "user.email=t@t", *a], cwd=d, stdout=subprocess.PIPE,
                                  stderr=subprocess.PIPE, text=True)

        def put(rel_, text="x"):
            p = os.path.join(d, rel_)
            os.makedirs(os.path.dirname(p), exist_ok=True)
            open(p, "w", encoding="utf-8").write(text)

        g("init", "-q", "-b", "main")
        put("app/src/main/java/A.java", "a")
        put("gate/x.py", "a")
        g("add", "-A")
        g("commit", "-q", "-m", "base")
        g("switch", "-q", "-c", "feature")

        def commit(msg):
            g("add", "-A")
            g("commit", "-q", "-m", msg)

        put("app/src/main/java/A.java", "b"); commit("plain app change")                     # must pass
        put("gate/x.py", "weakened"); commit("builder output")                               # untagged gate change: must be caught
        put("app/build.gradle", "minifyEnabled false"); commit("more builder output")        # untagged build.gradle: must be caught
        put("settings.gradle", "x"); commit("another")                                       # untagged settings.gradle: caught
        put("gradle.properties", "x"); commit("another 2")                                   # untagged gradle.properties: caught
        put(".github/workflows/v.yml", "x"); commit("another 3")                             # untagged workflow: caught
        put("docs/a.md", "x"); commit("another 4")                                           # untagged docs: caught
        put("tools/a.sh", "x"); commit("another 5")                                          # untagged tools: caught
        put(".opencode/agents/b.md", "x"); commit("another 6")                               # untagged agent file: caught
        put("gate/y.py", "ok"); commit("lead edit [lead]")                                   # tagged: must pass
        put("app/src/main/java/FooTokens.java", "t"); commit("tokens")                       # watch only
        n, bad, watch = range_report(d, "main")
        names = {b[1] for b in bad}
        want_caught = {"builder output", "more builder output", "another", "another 2", "another 3", "another 4", "another 5", "another 6"}
        if names != want_caught:
            problems.append(f"range: caught {sorted(names)} wanted {sorted(want_caught)}")
        if any("lead edit" in b[1] or "plain app change" in b[1] for b in bad):
            problems.append("range: over-blocking a tagged or plain commit")
        if not any("FooTokens" in w[1] for w in watch):
            problems.append("range: new *Tokens* file was not put on the watch list")
        # worktree mode
        put("app/build.gradle", "minifyEnabled false again")
        put("app/src/main/java/B.java", "fine")
        locked, w = classify(worktree_changes(d))
        lp = {p for p, _ in locked}
        if "app/build.gradle" not in lp:
            problems.append("worktree: edit of app/build.gradle not caught")
        if any("B.java" in p for p in lp):
            problems.append("worktree: plain app file wrongly blocked")
    return problems


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("mode", choices=["worktree", "range", "selftest"])
    ap.add_argument("base", nargs="?", default="origin/main")
    ap.add_argument("--name")
    a = ap.parse_args()
    if a.mode == "selftest":
        p = selftest()
        common.record(a.name or "ctl-premerge", not p, "locked-path changes are caught, tagged and plain changes pass" if not p else "; ".join(p))
        sys.exit(1 if p else 0)
    if a.mode == "worktree":
        locked, watch = classify(worktree_changes(common.ROOT))
        n = "working tree"
        bad = locked
    else:
        n, bad_commits, watch = range_report(common.ROOT, a.base)
        bad = bad_commits
        n = f"{n} commits"
    ok = not bad
    if a.mode == "worktree":
        detail = f"{n}: {len(bad)} locked-path changes" + ("" if ok else ": " + ", ".join(p for p, _ in bad[:10]))
    else:
        detail = f"{n}: {len(bad)} untagged commits touch locked paths" + ("" if ok else ": " + "; ".join(f"{s} '{m}' {[p for p, _ in l][:4]}" for s, m, l in bad[:6]))
    if watch:
        detail += f" | WATCH (lead must look): {[w[1] if len(w) == 3 else w[0] for w in watch][:8]}"
    if a.name:
        common.record(a.name, ok, detail)
    else:
        print(("PASS " if ok else "BLOCKED ") + detail)
    sys.exit(0 if ok else 1)


if __name__ == "__main__":
    main()
