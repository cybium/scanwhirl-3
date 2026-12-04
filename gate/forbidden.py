#!/usr/bin/env python3
"""gate/forbidden.py - LEAD-OWNED. The builder may not edit this file or gate/config.json.

Scans app/src for patterns that the rebuild rules forbid (see STATE.md B1 and 05_DESIGN_TOKENS.md).
Usage:  python -I gate/forbidden.py [--paths app/src/debug app/src/main] [--json out.json]
Exit code 0 = no violations, 1 = violations, 2 = gate itself broken (never ignore a 2).
"""
import argparse, fnmatch, json, os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
CFG = json.load(open(os.path.join(HERE, "config.json"), encoding="utf-8"))

EXTS = tuple(CFG["extensions"])
TOKEN_GLOBS = CFG["token_files"]
ALLOWED_SP = set(CFG["allowed_sp"])
ALLOWED_DP = set(CFG["allowed_dp"])
PALETTE = {c.upper() for c in CFG["palette_rgb"]}


def rel(p):
    return os.path.relpath(p, ROOT).replace(os.sep, "/")


def is_token_file(r):
    return any(fnmatch.fnmatch(r, g) for g in TOKEN_GLOBS)


def strip_comments(text, ext):
    if ext == ".xml":
        return re.sub(r"<!--.*?-->", lambda m: "\n" * m.group(0).count("\n"), text, flags=re.S)
    text = re.sub(r"/\*.*?\*/", lambda m: "\n" * m.group(0).count("\n"), text, flags=re.S)
    # line comments, but not inside a string literal containing // (urls): good enough, we never need urls
    return re.sub(r"(?m)(?<!:)//.*$", "", text)


# (id, regex, applies_to_exts, skip_in_token_files, only_in_release_set, message)
R = re.compile
RULES = [
    ("hex-literal", R(r"#[0-9A-Fa-f]{6}\b|#[0-9A-Fa-f]{8}\b|\b0x[0-9A-Fa-f]{8}\b|\bColor\.(?:WHITE|BLACK|RED|GREEN|BLUE|GRAY|GREY|YELLOW|CYAN|MAGENTA|DKGRAY|LTGRAY)\b"),
     (".java", ".kt", ".xml"), True, False, "colour literal outside a token file"),
    ("dp-literal-java", R(r"\bdp\(\s*-?\d|\bsp\(\s*-?\d|\bpx\(\s*-?\d|TypedValue\.applyDimension|getDisplayMetrics\(\)\.(?:density|scaledDensity)|\bdensity\s*\*"),
     (".java", ".kt"), True, False, "dimension literal or density maths outside a token file"),
    ("dp-literal-kotlin", R(r"(?<![\w.])-?\d+(?:\.\d+)?\.(?:dp|sp)\b|\bfontSize\s*=\s*-?\d|\bsetTextSize\(\s*(?:TypedValue\.\w+\s*,\s*)?-?\d"),
     (".java", ".kt"), True, False, "dp/sp number literal outside a token file"),
    ("dimension-xml", R(r"=\s*\"-?\d+(?:\.\d+)?(?:dp|sp|px|dip)\""),
     (".xml",), True, False, "dp/sp/px literal in XML outside a token file"),
    ("hide-clipping", R(r"\bellipsize\b|\bsetEllipsize\b|\bmaxLines\b|\bsetMaxLines\b|\bsetSingleLine\b|\bsingleLine\b|\bTextOverflow\b|\bsoftWrap\s*=\s*false|android:lines\b|\bsetLines\(|\bminLines\b.*\bmaxLines\b"),
     (".java", ".kt", ".xml"), False, False, "ellipsize/maxLines/overflow used (text must wrap, container must grow)"),
    ("font-scale-override", R(r"\bfontScale\b|\bfont_scale\b|\bscaledDensity\b|\bTextSizePrefs\b|\btextScale\b|\bsetFontScale\b|\bLocalDensity\b.*\bfontScale"),
     (".java", ".kt", ".xml"), False, False, "system font scale clamped, overridden or replaced"),
    ("date-format", R(r"DateFormat\.(?:SHORT|MEDIUM|LONG|FULL|getDateInstance|getDateTimeInstance|getTimeInstance)|ofLocalizedDate|ofLocalizedDateTime|new\s+SimpleDateFormat\(\s*\"[^\"]*\"\s*\)|DateFormat\.format\("),
     (".java", ".kt"), False, False, "locale-less or SHORT date format (use dd/MM/yyyy with Locale(\"en\",\"IN\"))"),
    ("auto-copy-suffix", R(r"\"\s*\(\"\s*\+|\+\s*\"\)\"|\"[^\"]*\(%d\)[^\"]*\"|\"[^\"]*\(\$\{?\w+\}?\)\"|\bnextCopyName\b|\buniqueName\b"),
     (".java", ".kt"), False, False, "automatic \"(2)\" style name suffix"),
    ("dismiss-x", R(r"\bic_close\b|\bic_clear\b|\bic_x\b|\bic_cancel\b|\bic_dismiss\b|\bbtn_close\b|R\.string\.cancel\b|\"Cancel\""),
     (".java", ".kt", ".xml"), False, False, "close/X/Cancel dismiss glyph or label (only dialogs may say Discard/Keep editing)"),
    ("test-switch", R(r"\bTEST_BUILD\b|\bBuildConfig\.DEBUG\b|\bisTestBuild\b|act as a Free|actAsFree|\bforcePro\b|\bdebugPro\b|\bunlockPro\b"),
     (".java", ".kt", ".xml"), False, True, "test/debug switch in the release source set (src/main)"),
    ("network", R(r"android\.permission\.INTERNET|\bHttpURLConnection\b|\bOkHttp\b|\bjava\.net\.URL\b|\bWebView\b|\bFirebase\b|\bAnalytics\b"),
     (".java", ".kt", ".xml"), False, False, "network / analytics code or permission"),
]

SP_DECL = [R(r"\bSP_\w+\s*=\s*(\d+(?:\.\d+)?)f?\b"), R(r"\bSP_\w+\s*=\s*(\d+(?:\.\d+)?)\.sp\b"), R(r"name=\"sp_\w+\"[^>]*>\s*(\d+(?:\.\d+)?)sp<")]
DP_DECL = [R(r"\bDP_\w+\s*=\s*(\d+(?:\.\d+)?)f?\b"), R(r"\bDP_\w+\s*=\s*(\d+(?:\.\d+)?)\.dp\b"), R(r"name=\"dp_\w+\"[^>]*>\s*(\d+(?:\.\d+)?)dp<")]
HEX = R(r"#([0-9A-Fa-f]{8}|[0-9A-Fa-f]{6})\b|\b0x([0-9A-Fa-f]{8})\b")


def num(s):
    f = float(s)
    return int(f) if f == int(f) else f


def scan(paths):
    out = []
    files = 0
    for base in paths:
        b = os.path.join(ROOT, base)
        if not os.path.exists(b):
            print(f"GATE BROKEN: path does not exist: {base}", file=sys.stderr)
            sys.exit(2)
        for dp_, dn, fn in os.walk(b):
            dn[:] = [d for d in dn if d not in ("build", ".gradle")]
            for f in fn:
                if not f.endswith(EXTS):
                    continue
                p = os.path.join(dp_, f)
                r = rel(p)
                ext = os.path.splitext(f)[1]
                try:
                    raw = open(p, encoding="utf-8").read()
                except UnicodeDecodeError:
                    raw = open(p, encoding="latin-1").read()
                files += 1
                text = strip_comments(raw, ext)
                tok = is_token_file(r)
                release = r.startswith("app/src/main/")
                for rid, rx, exts, skip_tok, rel_only, msg in RULES:
                    if ext not in exts or (skip_tok and tok) or (rel_only and not release):
                        continue
                    for m in rx.finditer(text):
                        line = text.count("\n", 0, m.start()) + 1
                        out.append(dict(rule=rid, file=r, line=line, text=m.group(0)[:60], message=msg))
                if tok:  # token files must stay inside the approved scales and palette
                    for rx in SP_DECL:
                        for m in rx.finditer(text):
                            v = num(m.group(1))
                            if v not in ALLOWED_SP:
                                out.append(dict(rule="type-scale", file=r, line=text.count("\n", 0, m.start()) + 1,
                                                text=m.group(0)[:60], message=f"{v} sp is not in {sorted(ALLOWED_SP)}"))
                    for rx in DP_DECL:
                        for m in rx.finditer(text):
                            v = num(m.group(1))
                            if v not in ALLOWED_DP:
                                out.append(dict(rule="grid", file=r, line=text.count("\n", 0, m.start()) + 1,
                                                text=m.group(0)[:60], message=f"{v} dp is not in the approved set {sorted(ALLOWED_DP)}"))
                    for m in HEX.finditer(text):
                        h = (m.group(1) or m.group(2)).upper()
                        rgb = h[-6:]
                        if rgb not in PALETTE:
                            out.append(dict(rule="palette", file=r, line=text.count("\n", 0, m.start()) + 1,
                                            text=m.group(0), message="colour not in the approved palette (05_DESIGN_TOKENS.md section 3)"))
    return out, files


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--paths", nargs="*", default=CFG["default_paths"])
    ap.add_argument("--json")
    a = ap.parse_args()
    v, n = scan(a.paths)
    by = {}
    for x in v:
        by[x["rule"]] = by.get(x["rule"], 0) + 1
    print(f"forbidden.py: scanned {n} files, {len(v)} violations")
    for k in sorted(by):
        print(f"  {k}: {by[k]}")
    for x in v[:60]:
        print(f"  {x['file']}:{x['line']} [{x['rule']}] {x['text']!r} - {x['message']}")
    if len(v) > 60:
        print(f"  ... {len(v) - 60} more (see --json)")
    if a.json:
        json.dump(dict(files=n, violations=v, by_rule=by), open(a.json, "w", encoding="utf-8"), indent=1)
    sys.exit(1 if v else 0)


if __name__ == "__main__":
    main()
