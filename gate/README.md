# gate/ (LEAD-OWNED)

Nothing in this folder, in `.github/`, `tools/`, `docs/` or `.opencode/` may be changed by the builder. The builder's permission file
(`.opencode/agents/builder.md`) denies it, `gate/premerge.py` flags any such change, and CI fails an untagged commit that touches them.

## What each file does
| file | job |
|---|---|
| `forbidden.py`, `config.json` | static scan of `app/src`: colour / dp / sp / px literals outside token files, type scale 11-24, ellipsize / maxLines, X / Cancel, "(2)" names, test switches in `src/main`, network, probe tampering. Report goes only to `work/gate-out/forbidden.json`. |
| `dump_check.py` | every clickable in the uiautomator dump is at least 48 x 48 dp (the measure for touch targets). |
| `probe/` | the clipping probe (Java library, debug builds only). Walks the real view tree: each text against its own box, against every non-scrolling parent, against the window; zero-size text; text size in sp. |
| `probe_check.py` | decides pass or fail from the probe's JSON. |
| `control/` | a tiny app full of known-bad labels and targets. CI must see every bad one reported and every good one left alone. |
| `fixtures/` | known-bad and known-good inputs for the offline controls. |
| `controls_offline.py` | runs all offline controls, then breaks each rule on purpose (mutation test) and checks a control notices. |
| `apk_check.py` | no INTERNET permission; the probe is in the debug APK and not in the release APK. |
| `premerge.py` | pre-merge diff check (locked paths). |
| `device_run.py` | drives a CI emulator set to the owner's phone: records what it really is, installs, then opens EVERY screen and dialog in `screens.json` (taps by text, fictional PDFs seeded) at font 1.0 and 2.0 and saves probe JSON, dump and screenshot for each. |
| `device_check.py` | the emulator must be the phone: 1080x2460, 480 dpi (360 dp wide), Android 14 (API 34), real screenshot 1080x2460. Anything else FAILS. The probe repeats the check from inside the app (`display` record). |
| `ci_avd.py` | sets the virtual phone's screen before it starts (the check above proves whether it worked). |
| `screens.json`, `screens_check.py` | the lead-owned list of every Activity, screen and dialog and how to open it. FAILS if the manifest (source and built APK) has an Activity not listed, or the app creates a dialog that is not counted, or a listed screen could not be opened. Negative control: an Activity in the control app that is deliberately not listed. |
| `seed_pdfs.py` | makes the fictional PDF files the device run puts in the library (nothing real, nothing downloaded). |
| `verdict.py` | one pass or fail per CI job. A required check that did not run counts as FAIL. Checks listed under `report_only` in `config.json` are printed but never counted. |

## Where the clipping probe lives and how it is injected
`gate/probe/` is a separate Gradle module. The app does not mention it. CI adds it from outside with `tools/probe.init.gradle`
(`debugImplementation project(':swprobe')`), so the release APK never contains it. Its manifest declares a content provider
`<applicationId>.swprobe`; `device_run.py` asks it to scan and reads `files/swprobe.json` with `run-as`.

## How a builder change could remove or weaken the probe, and what stops it
| attempt | what stops it |
|---|---|
| delete or hide the provider in the manifest (`tools:node="remove"`, `exported=false`) | `app-probe-wired` fails (no answer, or no text seen); the `probe-tamper` rule flags the name |
| exclude the module in `app/build.gradle` / `settings.gradle` / `gradle.properties` | `premerge.py` blocks any change to those files; `app-apk-probe-debug-present` fails |
| edit `gate/`, `tools/`, `.github/` | builder permission deny; `premerge.py`; CI fails an untagged commit touching them |
| mention the probe in app code (reflection, hooks) | `probe-tamper` rule |
| draw text on a Canvas instead of a TextView | NOT stopped: the probe cannot see it. The `canvas-text` rule lists every use for the lead to read, and screenshot review still applies |
| put clipped text inside a ScrollView | partly accepted: a scrolling parent may hold content longer than its window. The label's own box is still checked (taller / wider / ellipsized) |
| remove the check from the workflow | NOT stopped by CI alone (a branch can edit its own workflow). The lead runs `premerge.py worktree` before committing builder output, and `main` is protected |
| the probe cannot list dialog windows on some Android version | the app gate FAILS instead of passing (`windows` must be `all-windows`) |
| add a new Activity, or a new dialog, that no gate opens | `app-screens-listed` and `app-screens-apk` FAIL until the lead registers it in `screens.json` (a locked path) |
| hide a screen from the device run by making it unreachable by taps | `app-screens-opened-*` FAILS for any listed screen that cannot be opened |
| place two buttons, or text and a button, on the same pixels | `app-overlap-*` FAILS (probe checks every pair, not parent and child) |
| make a button small but off screen | `app-c48-*` fails it (required; the dump cannot see below the fold, the probe can) |
| run the checks on a wider screen than the phone | `*-device-match` and the probe `display` record FAIL |

## Rules for changing anything here
A change to a threshold, a rule or a fixture is logged in `STATE.md` with a reason. Commit messages for lead-written changes carry `[lead]`.
