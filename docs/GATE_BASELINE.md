# GATE_BASELINE: every gate run on the untouched 3.0 app

Written 2026-12-04 by the lead. App under test: `main` at `24c6e36`, byte-identical (`git diff main s3/gate-first -- app settings.gradle build.gradle gradle.properties` is empty).
Evidence: CI run 47313349911 on branch `s3/gate-first` (jobs "Gate controls" and "Gates on the app"), a debug build with the lead's probe added from outside.
Everything in this file came from that run or from the local commands named in it. Nothing here was run on a phone.

## 1. What the gates reported on the 3.0 app (launch screen only)
| gate | result | what it said |
|---|---|---|
| app-static | **FAIL** | 100 violations, all in 4 old files: colour literals 27, dp numbers in Java 59, dp/sp numbers Kotlin-style 3, dp in XML 2, ellipsize/maxLines 2, locale-less dates 2, X/Cancel 3, "(2)" name suffix 1, `Color.argb`-style call 1. By file: `MainActivity.java` 90, `icon.xml` 5, `Documents.java` 3, `styles.xml` 2. |
| app-premerge | PASS | 5 commits, none touches a locked path without the `[lead]` tag. WATCH: `.gitignore` changed (mine). |
| app-apk-permissions | PASS | release APK asks for no INTERNET (only the app's own receiver permission). |
| app-apk-probe-release-absent | PASS | probe is not in the release APK. |
| app-apk-probe-debug-present | PASS | probe is in the debug APK. |
| app-probe-wired | PASS | probe answered, all windows visible, 13 texts seen. |
| app-dump-1.0 | PASS | 7 touch targets, 0 under 48 dp. |
| app-dump-2.0 | PASS | 7 touch targets, 0 under 48 dp. |
| app-probe-1.0 | **FAIL** | 6 of 13 texts are off the type scale: "Your documents" 30 sp, "Start with a scan" 17 sp, "0 PDFs" 13 sp, "Library" / "Scan" / "Tools" 13 sp. No clipping. |
| app-probe-2.0 | PASS | 13 texts, 0 clipped at font scale 2.0 (type scale is not judged at 2.0). I looked at the 2.0 screenshot myself: nothing visibly cut. |

Job result: **red, as expected** (2 of 10 required checks fail). Red means the old app breaks the new rules; it is not a CI fault.
Debug build 46 s on a warm Gradle cache. APK sizes were printed by CI but not recorded as a gate (there is no agreed size budget).

## 2. What the gates could NOT check (said plainly)
- **Only the launch screen was opened.** Every other screen of the app is unchecked. Each milestone must add its own screens to the device run.
- **48 dp is measured only for nodes on screen.** The uiautomator dump omits anything below the fold. The probe lists every clickable including off-screen ones (see section 4b) but no gate uses that list yet. This is an owner decision (report, question 1).
- **Text drawn on a Canvas** (not a TextView) is invisible to the probe. The `canvas-text` rule lists such code for the lead to read; it does not block.
- **Frames from CI are not the real frames.** The CI emulator screenshots are 1080 x 1920, real clock, no demo status bar. Only the phone session (1080 x 2460, 10:00) counts for review. `capture.py` has not been run on a phone.
- **Font scale 2.0 is the strictest test, not the phone's own maximum.** Infinix may offer less. The phone session records the real number.
- **Hindi** is not checked by any gate yet (3.0 has no Hindi). Hindi frames come from the phone session.
- **A screen with a dialog or sheet** is only checked if the harness opens it. The probe does see dialog windows (proved by the control).
- **Nothing proves a builder cannot remove the check from a workflow on its own branch.** Defences: builder cannot edit `.github/`; the lead runs `premerge.py worktree` before committing builder output; `main` is protected.

## 3. Negative controls: every one, and whether it failed correctly
"Caught" means the gate reported the known-bad case. All results are from CI run 47313349911 unless noted.
| control | feeds the gate | expected | result |
|---|---|---|---|
| 20 static fixture cases (`gate/fixtures/static/`) | hex colour; off-scale sp; off-grid dp; off-palette colour; `dp(8)` + raw `setPadding`; Kotlin-style `8.dp`; `dp` in XML; ellipsize + maxLines; "(2)" suffix; `"Cancel"` + `ic_close`; test switch in `src/main`; INTERNET in manifest; SHORT date; fontScale override; probe reference; short hex in XML; `Color.parseColor` | each named rule fires | **caught** (ctl-static PASS) |
| clean fixture; test switch in `src/debug`; Canvas text | good code and allowed cases | no violation (Canvas text: review item only) | **silent** (ctl-static PASS) |
| path outside the repo (`--paths ..`) | the old gate accepted it and scanned the whole Desktop | refused with exit 2 | **refused** |
| `--json x.json` option | the old gate wrote a file anywhere | option gone, no file | **gone** |
| 40 dp and 38 dp dump fixtures | dump check | each flagged once; 48 dp+ targets pass; other packages ignored | **caught** (ctl-dump PASS) |
| 40 dp clickable on a real emulator at font 1.0 and 2.0 | dump of the control app | exactly the 40 dp one flagged, the 56 dp one not | **caught** (ctl-dump-device-1.0 / 2.0 PASS) |
| clipped label: fixed-height box (text taller than box) | probe | `taller-than-box` | **caught** (ctl-probe-main-1.0 / 2.0) |
| ellipsized label | probe | `ellipsized` | **caught** |
| label cut by a short parent | probe | `cut-by-parent` | **caught** |
| label squeezed to nothing; label moved far below the window | probe | `collapsed-to-zero`; `cut-by-parent`/`off-window` | **caught** (ctl-probe-offscreen-1.0) |
| 13 sp text | probe | type-scale finding at 1.0 | **caught** |
| good wrapped label (positive control) | probe | no finding at 1.0 and 2.0 | **silent** at 1.0; at 2.0 it first produced a false alarm (see below), fixed |
| same long content inside a ScrollView | probe | no finding | **silent** (ctl-probe-scroll-1.0) |
| clipped label inside a dialog window | probe | `taller-than-box` | **caught** (ctl-probe-dialog-1.0) |
| probe decision logic on 4 JSON fixtures | probe_check | clean passes; clipped, off-scale, empty fail | **correct** (ctl-probe-logic) |
| locked-path changes in a throw-away git repo | premerge | untagged change to gate, workflow, docs, tools, `.opencode`, `app/build.gradle`, `settings.gradle`, `gradle.properties` flagged; tagged change and plain app change pass | **correct** (ctl-premerge) |
| INTERNET permission text; APK with and without the probe | apk_check | INTERNET flagged; probe recognised only when present | **correct** (ctl-apk) |
| workflow text | workflow check | piped verdict line, `continue-on-error` on the verdict, or the probe removed from the workflow are flagged | **correct** (ctl-workflow) |
| mutation test | every rule, the sp/dp/palette lists, the 48 dp threshold, the probe logic and the locked-path list are broken one at a time | a control notices every break | **noticed every time** (ctl-mutation PASS) |

Proof that the controls can fail (not only pass), in the order it happened:
- **Run 47311026047:** the control app and the real app did not build (I had saved a stray byte-order mark into the probe source). 8 of 13 controls and 9 of 10 app checks were missing or failed in the verdict file, **but the CI job came out GREEN**. Cause: the verdict command was piped into `tee`, which hides its exit code. This is exactly the "gate that cannot fail" trap. Fixed: no pipe, the verdict script writes the summary itself, and `ctl-workflow` now flags any piped or `continue-on-error` verdict step.
- **Run 47311677238:** job red this time. 3 controls failed honestly: (a) the good label was flagged at font 2.0 (my probe used `getLineWidth`, which counts the trailing space; now `getLineMax`); (b) a label squeezed to height 0 was skipped by the probe (now reported as `collapsed-to-zero`); (c) my "cut by parent" case could not happen as written, because Android squeezes a wrap_content child (case redesigned).
- **Run 47312533856:** 1 control failed: a label moved far below the window was not caught because the probe ignored `translationY`. Added.
- **Run 47313349911:** all 15 controls PASS; the controls job is green.
- **Local, before the first push:** the mutation test said "static rule dp-literal-kotlin can be deleted and no control notices", and the same for `dimension-xml`. Two fixtures were missing; added.
- **Local, final (the mutations by hand):** (1) deleting rule `hide-clipping` makes the ellipsize fixture fail; (2) a 48 dp threshold of 0 misses the 40 dp target; (3) a blind probe check passes the clipped and off-scale fixtures; (4) an empty locked-path list misses 8 untagged commits and the `build.gradle` edit; (5) a piped verdict line is flagged; (6) unmodified code: no problem anywhere.

## 4. The two spike findings
**a. Which label did spike A report as clipped at font 2.0?** It was the third list card's name, "Admission form 2026-27 for the ent...", 7 lines at 2.0. It was a **false alarm of the builder's own counter**. Numbers from the lead's probe on spike A (run 47313359043, branch `trace/spike-a`): the widest line measures 629.1 px with `getLineWidth` against 618 px available; with `getLineMax` it is 612.1 px, which fits. `getLineWidth` counts the trailing space at the end of a wrapped line. The label's height fits exactly (593 px of 593 px). No other text has that signature. I did not see this label in a screenshot (it is below the fold); the numbers decide.
**b. Why "1 small target of 15" in the self-report but "0 under 48 dp" in the dump?** Two reasons, both shown in the probe's clickable list: (1) the self-report counts every clickable view in the tree (15), including those below the fold, while the dump lists only what is on screen. In the old 320 x 640 run the dump saw 8 (font 1.0) and 7 (font 2.0) of the 15; in the new run 5 (1.0) and 7 (2.0) of the 15 were below the fold; (2) the one small target is the bottom navigation's "Scan" label, 91.0 x 24.0 dp, a clickable label nested inside a 51 dp clickable item, and it was off screen, so the dump never saw it. Both numbers were correct; they measured different things. For gates the dump stays the measure, but it cannot see below the fold. That is an owner decision (report, question 1).

## 5. capture.py non-phone parts (dry run, no phone connected: `adb devices` was empty)
- `session --simulate` with two Phase A frames, languages en + hi, font scales 1.0 + 1.3: 8 frames, 24 tiles + 8 full frames, all 1080 x 2460, tiles 1080 x 820, `SESSION.json` valid.
- A 1080 x 2400 frame: session marked **INVALID**, "BAD SIZE" listed (control: caught).
- A second session for the same milestone: refused.
- `check` with no phone: stops with a clear message; it did not touch any device.
- `canary`: 7 canary images made; I opened R1 and read its code, clipped label and red squares correctly. Answers go to `work/canary_ANSWERS.json`, which is not published to reviewers.
- NOT run: anything that talks to a phone (demo status bar, font scale, screencap, versionCode read, mixed-build check).
