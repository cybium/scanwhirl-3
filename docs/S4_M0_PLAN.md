# S4: plan for M0 (Free-state frames). No code. Nothing here has been started.

Written 2026-12-04 by the lead. Facts marked **[phone]** come from the one read-only command `python tools/capture.py check` run on the owner's phone today. Everything else is marked as plan or as not yet verified.

## 1. What the phone told me [phone]
| item | value |
|---|---|
| phone | Infinix X6711, Android 14 (API 34), 1080 x 2460, 480 dpi = 360 dp wide (CI emulator now matches exactly) |
| font size now | 1.0 (the phone's largest is still unknown) |
| language now | en-IN |
| `com.scanwhirl.app` (the Play build) | **version 1.2.2, code 26111602**, installed by Google Play |
| `com.scanwhirl.app.test` | version 1.3.1, code **26112701**, not from Play (a test APK) |
| `com.scanwhirl.app.demo` | version 1.3.0, code 26112001, not from Play |
| `com.scanwhirl.touchdriver` | version 1.0, not from Play. **I do not know what it is.** I did not touch it. |

## 2. Your question: can real Free-state frames come from the Play build?
**Short answer: not for most screens. Use the test build for those, and the Play build for one frame.**

1. **The Play build on your phone is 1.2.2, older than the 1.3.x we are redesigning.** Phase A reviewed 1.3.1 (code 26112701). Frames from 1.2.2 would show a different app. (Whether Play will offer you 1.3.x depends on your tester settings; I cannot see that.)
2. **The Play build holds your real documents.** Rule: fictional data only. Capturing the Library or any document screen from it is not allowed.
3. **Better source for Free state: `com.scanwhirl.app.test` (1.3.1, code 26112701).** Phase A's notes say this test build has a Settings row, "Testing: act as a Free user", that shows the Pro gate (ledger D-33-F1, code map 2.3). Turning it on gives Free-state screens of the exact UI Phase A reviewed. Its library is the fictional Phase A data (I believe; **not verified**, I will look at the first frame).
4. **The Play build is still the only source for the Pro price and the Unlock button**, because the price comes from Google Play. The one frame to take from it is Me > Pro, which shows no documents. It will say 1.2.2 in the manifest so nobody mistakes it for 1.3.x.
5. **Frames I cannot get from either build:** the Protect password sheet (the Play build blocks screenshots there; the debug-only switch that turns that off does not exist in the installed builds). I will record it as "not captured in M0" and take it from the rebuild later. Same for any other screen that comes back black (see 4.3).

## 3. What is not verified yet (I will not claim any of it until it is)
- That the "act as a Free user" switch exists and works in the installed `.test` build (source reading says yes; nothing was opened on the phone).
- Which exact APK is `.test`: compare its SHA-256 with the two known values (FINAL-REPORT's `B3A1CB50...` and release-final-4's `01B7DA40...`). This needs one read-only copy of the APK file from the phone to the laptop (scratch folder, never to the repo).
- That `.test` and `.demo` hold only fictional documents.
- Whether any screen is black in a screenshot.

## 4. The M0 steps (who does what)
**4.1 Lead, read-only on the phone, needs your OK** (these are not the single command you allowed today):
- read the installed versions (done today) and `pm path` of the three ScanWhirl apps;
- copy `.test`'s APK to a scratch folder on the laptop and compute its SHA-256.

**4.2 Lead, on the laptop only:**
- write `tools/screens/M0.json`: the screens to capture, taken from the 50 Phase A frames plus the missing ones in plan 07 (empty Library and 3-document Library, Tools, Settings, Sign editor with an unsaved edit then Back to show the Discard sheet, OCR page mode, Hindi Library, Compress setup, Form photo, Pro with price and Unlock). Each screen says which app it comes from and whether the Free switch must be ON;
- update `docs/OWNER_CAPTURE_GUIDE.md` with the exact screen-by-screen steps.

**4.3 One check frame first (you, 3 minutes):** you open Settings in the test build and turn on the Free switch; the script takes one frame. I look at it: not black, not 1.2.2, no real names, switch visibly ON. **If this fails, I stop and tell you; nothing else starts.**

**4.4 The session (you, about 45 minutes):** the script asks for each screen in order; you open it and press Enter. It sets the 10:00 status bar itself and puts it back. English, then Hindi; font 1.0, then the phone's biggest. It rejects any frame that is not 1080 x 2460.

**4.5 Lead and reviewers:** I check sizes, status bars, tiles and that no real document names appear. Fresh reviewers do closure checks on the ledger rows that were waiting for Free-state frames. I write `GO_NOGO_M0.html` (10 minutes to read). You sign off.

## 5. What I need from you (only these)
1. **OK to run the read-only commands in 4.1.** (Yes / No)
2. **What is `touchdriver`?** If it is a leftover from Phase A and you no longer need it, you may uninstall it (Settings > Apps > find it > Uninstall). I do not know what permissions it has; I am not asking you to remove it, only to decide.
3. **Optional:** to try to get 1.3.x on the Play build, open Google Play > your profile picture > Manage apps and device > Updates, and look for ScanWhirl. If there is an Update button, tell me before you press it (it replaces the 1.2.2 build and changes what the Pro frame shows).

## 6. Not planned in M0
No builder, no M1, no code, no installing anything on your phone.
