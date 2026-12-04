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

---

# UPDATE 2026-12-04 (after the owner's review of S3): the baseline on the phone's screen, every screen

Sections 1 to 5 above describe the first baseline (420 dpi, launch screen only, run 47314380454). This update replaces it. It was measured on the 3.0 app (`main` `24c6e36`, app tree unchanged) by the CI run named in section U7.

## U1. The emulator is now the owner's phone
| | before | now |
|---|---|---|
| screen | 1080 x 1920 screenshots, 420 dpi = about 411 dp wide, API 36 | 1080 x 2460, 480 dpi = 360 dp wide, API 34 (Android 14) |
| proof | none (the gate never looked) | `device_check.py` records `wm size`, `wm density`, the API level and the size of a real screenshot; the job FAILS if any differs from the phone. The probe repeats it from inside the app (`display` record). CI reported: "ran on 1080x2460 at 480 dpi, API 34, screenshot [1080, 2460]; same as the phone". |
Controls: `ctl-device-logic` (offline: 420 dpi, 1080x1920, API 36, wrong screenshot, empty record are all rejected) and `ctl-device-match`.

## U2. What changed on the same Library screen, 420 dpi to 480 dpi (measured, runs 47314380454 and 47321872514)
- Clipped texts: 0 before, 0 now, at font 1.0 and 2.0. **The expected extra clipping at 360 dp did not appear on this screen.**
- What did change is wrapping: the Library's sub-title and the empty-state sentence wrap to one more line at 1.0 (1 to 2 lines), and at 2.0 the sub-title goes from 2 to 3 lines and the "Import PDF" button label from 1 to 2 lines. Nothing was cut because the layout grows.
- 48 dp on the launch screen: 0 small at both scales before and now.

## U3. Coverage: 17 screens and dialogs instead of 1
Listed in `gate/screens.json`; every one is opened at font 1.0 and 2.0 by taps (fictional PDFs seeded, one Hindi file name, one very long name):
library with documents, tools, choose-a-PDF dialog, library dark theme, library with a search that matches nothing, empty library, "add a PDF first" dialog, PDF details, document-actions dialog, delete-confirmation dialog, compress settings, compress with the inline error, unreadable PDF, "could not read this PDF" dialog, compress result, full-size compare dialog, result saved.
**Reached by tapping only:** all of them (the app has one Activity; every screen is a route inside it, opened by tapping).
**Not probeable, said openly (5 kinds):** the camera, Android's file pickers, the share sheet, the progress dialogs (on screen for seconds), and six rare error messages (same dialog, different words). The first three are other apps' screens. Check these by eye in the phone session.
Controls: an Activity that is not listed (`ControlUnlistedActivity`) must be reported; an unlisted activity-alias and an uncounted dialog must be reported (`ctl-screens`).

## U4. What the gates found on those 17 screens at the phone's size (3.0 app)
- **Static scan:** 100 violations (unchanged).
- **Type scale at font 1.0:** text sizes in use: 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 22, 23, 28, 30 sp. Off the scale (11/12/14/15/18/20/24): 13, 16, 17, 19, 22, 23, 28, 30.
- **Clipping at font 2.0 and 1.0:** 0 findings in 17 screens (253 texts at 2.0).
- **Overlap:** 0 overlapping pairs in 17 screens (373 items compared at 1.0, 358 at 2.0).
- **48 dp, true size of every clickable (report only):** at font 1.0 two real small targets, both the Target-size field of Compress (324 x 46.3 dp; also seen in the dump); at 2.0 none. 120 clickables measured per scale, 2 below the fold at 2.0.
- **48 dp, dump:** one false alarm found and fixed: "Next page" showed 37.7 dp in the dump at font 2.0 but is 49.7 dp; the scroll area cut it at its edge (dump bound ends at 2159, the scroll area ends at 2159). The dump check now asks the probe for the true size of a button cut at a scroll edge (see STATE.md B6).

## U5. The "Scan" label, corrected
My S3 report said the spike's Scan label (91 x 24 dp) was nested inside a 51 dp item. **That was wrong.** I read the spike's source (`BottomNav.java` in `trace/spike-a`): the Scan slot is its own clickable FrameLayout with no minimum height, so it is 24 dp tall (the icon), sitting beside three 51.4 dp items. The earlier probe list shows the same: three LinearLayouts of 51.4 dp and one FrameLayout of 24 dp. It is a **real 48 dp failure**, not a false alarm, and the dump missed it only because it was below the fold. This is the reason I recommend promoting the all-clickables check to a required gate.
Proposed rule (for your decision): the 48 dp rule applies to the outermost clickable view of each chain, measured by its true layout size (the probe), on screen or not. A clickable inside another clickable is reported separately as a second TalkBack stop and should be made non-clickable. Today the all-clickables check is report-only and reports nested ones.

## U6. Overlap checks and their controls
The probe compares every text and every clickable of each window with every other, except a view and its own parent or child and a window-sized scrim; 4 px or more in both directions counts. Controls: a control screen with two buttons on the same pixels, two labels on each other and a button over a label (all must be reported), and neighbours that only touch, stacked labels and a card with a button inside it (none may be reported). `ctl-probe-overlap-1.0/2.0`: "3 planted overlaps caught, good neighbours left alone (19 items compared)".

## U7. Run numbers
**Final code run: 47330614784** (commit `0b2e50f`): Gate controls 22 of 22 PASS; Gates on the app fails 3 of 17 required checks (static scan, 48 dp dump at 1.0, type scale at 1.0), the other 14 pass. Earlier runs in this update: 47320529258 (workflow rejected by GitHub: a colon in a step name; never started), 47320676296 (emulator hung on `am start -W` at the 6th chain), 47321872514 (all 17 screens at both scales, all checks reported), 47324221383 and 47326386615 (the same chain stalled on its splash screen at font 1.0 for 75 s on the Google-services emulator image: not an app finding; fixed by a lighter image (no Google services) and a retry), 47328545647 (one screen not found at font 2.0 because the keyboard covered the result card; the harness now hides the keyboard and scrolls when it waits).

**Observation, not a gate finding:** on the phone-sized screen at font 2.0 the on-screen keyboard covers the Library's "No matching documents" card, so a user typing a search sees no result until the keyboard is closed (screenshot FAILED_library_no_match_2.0 in run 47328545647). Worth a look in M2.