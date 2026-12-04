# WO-ADR01-common: the debug component gallery (throw-away spike for ADR-01)

Purpose: the lead compares two UI toolkits by having you build the SAME small gallery in each. This is a measurement, not the product. Read this file and the toolkit file named in your task. Both are binding.

## Where code goes
This is a THROW-AWAY spike branch that is never merged. New files go under `app/src/main/` (not debug), because the lead must measure what the toolkit costs in a minified release build. In the real product a gallery like this would be debug-only; here it is not. Do not modify existing files except where the toolkit file allows it. The gallery is opened with `adb shell am start -n com.scanwhirl.app.v3test/org.scanwhirl.app.GalleryActivity`, so the class must be exactly `org.scanwhirl.app.GalleryActivity`, exported, declared in `app/src/main/AndroidManifest.xml`. Do not add INTERNET or any permission.

## Tokens (single token file, naming convention is enforced by `python gate/forbidden.py`)
One token file only (path in the toolkit file). Every colour, size, spacing and radius used anywhere else must come from it. Constants are named with prefixes `COLOR_`, `SP_`, `DP_`.
- Palette (Cyan Dark): COLOR_BG #0B171E, COLOR_PANEL #13242D, COLOR_SURFACE #1B303A, COLOR_INK #F1F8F8, COLOR_MUTED #A9C0C5, COLOR_ACCENT #60E2EE, COLOR_ON_ACCENT #092A31, COLOR_OUTLINE #5B7C86, COLOR_SELECTED #103B48, COLOR_ERROR #FFB4AB, COLOR_SCRIM #0B1720 at 65% alpha.
- Type sizes in sp, only these values: 11 (nav label), 12 (caption/meta/chip), 14 (body/button), 15 (card title), 18 (sheet title), 20 (screen title), 24 (display). Names: SP_MICRO, SP_CAPTION, SP_BODY, SP_ROW, SP_SHEET_TITLE, SP_TITLE, SP_DISPLAY. Font is the system default (Roboto). Weights: regular, medium or semibold only.
- Spacing in dp: DP_0=0, DP_S1=4, DP_S2=8, DP_S3=16, DP_S4=24, DP_S5=32, DP_S6=48. Screen side inset DP_S3. Minimum touch target DP_TOUCH=48. Radii: DP_R1=8, DP_R2=12, DP_R3=16, DP_R4=24. Stroke DP_STROKE=2 and DP_ICON_STROKE=1.75 (icons), DP_ICON=24.
No other numbers for size, spacing or colour anywhere.

## Components (each exists once, as a reusable unit, not copy-pasted)
1. TopBar: back arrow button (48x48 hit area) + title (SP_TITLE, semibold). No other trailing action required.
2. PrimaryButton: full width, min height 48 dp, radius R3, fill ACCENT, text ON_ACCENT SP_BODY medium. Disabled state: reduced emphasis AND a visible reason line under it.
3. SecondaryButton: same size, outlined with OUTLINE, text INK.
4. Chip: min height 48 dp hit area, radius R1, caption SP_CAPTION; selected state = SELECTED fill + 2 dp ACCENT outline + a check icon (never colour alone).
5. ListCard: thumbnail placeholder (a plain filled box DP_S6 square), name (SP_ROW semibold), meta line (SP_CAPTION muted: "2 pages · 158 KB · 04/12/2026"), overflow icon button (three dots) with a 48x48 hit area. The name wraps to as many lines as needed; the card grows.
6. BottomSheet (real, modal, with scrim): drag handle, title (SP_SHEET_TITLE), three rows Scan / Import / ID card (each min 48 dp high, icon + label). No close X and no Cancel button. Dismiss by tapping the scrim or system Back.
7. ConfirmDialog (real, modal): title "Leave without saving?", body, two text buttons "Keep editing" and "Discard" (Discard in COLOR_ERROR). Each button hit area >= 48 dp.
8. BottomNav (static): four items Library, Tools, a round Scan button, Me. Labels SP_MICRO. Each item >= 48x48.
Icons: simple outline vector drawables you write yourself in `app/src/main/res/drawable/` (arrow_back, more_vert, check, doc, scan, import, id). Stroke only, round caps and joins, 24 dp viewport, stroke width 1.75, colours via the token colours. No close/X icon.

## The gallery screen (one scrolling column, inset DP_S3)
TopBar "Component gallery" -> a Buttons section (PrimaryButton "Save"; SecondaryButton "Keep editing"; disabled PrimaryButton with reason "Below the minimum size for this form") -> Chips row "All", "Study", "Receipts" (Study selected; the row must wrap to a second line when it does not fit) -> three ListCards: "Electricity bill - November", the Hindi name "बिजली का बिल – नवंबर २०२६", and a very long name "Admission form 2026-27 for the entrance examination, scanned copy, front and back, final version" -> a button "Open sheet" and a button "Open dialog" (use SecondaryButton) -> BottomNav at the end of the column (not floating).
All strings go in Android string resources (`app/src/main/res/values/strings_gallery.xml`), including the Devanagari one.

## Self-report for the gate (required)
After the first layout, and again after every layout change, log one line each with `android.util.Log.i`:
- tag `SW_CLIP`: `total=<number of text elements> clipped=<number whose text does not fit completely in its box>`
- tag `SW_TARGET`: `total=<number of clickable elements> small=<number smaller than 48 dp in width or height>`
How to count is toolkit-specific (see the toolkit file). Report honestly: this report must be able to say `clipped=1` if text is cut. Do not special-case the gallery to make the numbers zero.

## Not allowed (the grep gate `python gate/forbidden.py` scans everything under app/src)
Literals for colour/size outside the token file; ellipsize, maxLines, singleLine, TextOverflow; any font-scale handling; DateFormat.SHORT or locale-less dates; "(2)" suffixes; ic_close or a "Cancel" label; network code. You may run `python gate/forbidden.py` yourself at the end and fix what it reports. You may not edit `gate/`.

## Report
Use the format in your agent instructions. In WHAT I DID NOT DO, list every `UNSURE:` item (APIs or versions you could not confirm).
