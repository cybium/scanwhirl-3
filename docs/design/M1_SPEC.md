# M1 visual contract (LEAD-OWNED; the builder reads it, never edits it)

Look: the owner's approved 1.3.0 Dark (calm dark teal, soft teal card borders, neutral grey card fill, one bright cyan accent). Light is the design file's sea glass.
Reference pictures: `ScanWhirl-Reboot\work\tiles\R130-01..06` (Dark). Every number below is a NAME from `ui/theme/Tokens.java`; every colour is a field of `Palette`. Never write a number or a colour.

## 0. Rules that apply to every component
- Colours only from `Theme.palette()`. Sizes only from `Tokens.px(context, Tokens.DP_*)`. Text sizes only `Tokens.SP_*` through `setTextSize(TypedValue.COMPLEX_UNIT_SP, Tokens.SP_*)`.
- Typeface: `Typeface.create(Tokens.FONT_MEDIUM, Typeface.NORMAL)` for medium roles, `FONT_REGULAR` otherwise. `setIncludeFontPadding(false)`.
- Text WRAPS and its container GROWS. Never ellipsize, never maxLines, never a fixed height below the content. Every container uses `minHeight`, never `height`, unless it is an icon, a thumbnail or the Scan disc.
- Every clickable view is at least `DP_TARGET` x `DP_TARGET`, measured on the view that is clickable (not on a child). No clickable inside another clickable.
- Every clickable has a `contentDescription` or visible text. Buttons report class `android.widget.Button` to accessibility.
- Pressed feedback: a `RippleDrawable` whose colour is `ink` at `ALPHA_PRESSED`. Disabled: whole view alpha `ALPHA_DISABLED`, not clickable.
- Right-to-left safe: use start/end padding and margins.

## 1. Text roles (class `Ui`, method `text(context, Role, text)`)
| Role | size | font | colour |
|---|---|---|---|
| DISPLAY | SP_DISPLAY | medium | ink |
| TITLE | SP_TITLE | medium | ink |
| SHEET_TITLE | SP_SHEET_TITLE | medium | ink |
| BODY_STRONG | SP_BODY_STRONG | medium | ink |
| BODY | SP_BODY | regular | ink |
| CAPTION | SP_CAPTION | regular | muted |
| MICRO | SP_MICRO | medium | muted |
Helpers `muted(TextView)`, `accent(TextView)`, `error(TextView)` recolour; they change nothing else.

## 2. Shapes (class `Ui`)
`Ui.rounded(context, fill, strokeColor, strokeDp, radiusDp)` returns a `GradientDrawable`: solid fill, optional stroke (strokeDp 0 = none), corner radius. Screen background `Ui.screenBackground()` = `GradientDrawable` TOP_BOTTOM from `bgTop` to `bgBottom`.

## 3. Card
Padding `DP_SPACE_1_5` on all sides. Background `rounded(card, cardBorder, DP_HAIRLINE, DP_R2)`. Nothing else (no shadow).

## 4. Buttons (class `Buttons`; each returns a `TextView`-based or `LinearLayout`-based clickable view)
All: minHeight `DP_TARGET`, horizontal padding `DP_SPACE_2`, vertical padding `DP_SPACE_1`, text BODY medium, centred, optional leading icon (24 dp, `DP_ICON`) with `DP_SPACE_1` gap, radius `DP_R3`, ripple.
- `primary`: fill `primary`, text and icon `onPrimary`, no stroke.
- `secondary`: fill `card`, stroke `DP_HAIRLINE` `cardBorder`, text `ink`, icon `accent`.
- `text`: no fill, no stroke, text `accent`, minWidth `DP_TARGET`.
- `danger`: like `text` but text `error` (used inside dialogs for destructive verbs).
Full-width use: the caller gives MATCH_PARENT width. Two side by side: weight 1 each with `DP_SPACE_1` between.

## 5. Icon buttons (class `IconButton`)
A `FrameLayout`, exactly `DP_TARGET` x `DP_TARGET`, clickable, with a centred `ImageView` of `DP_ICON`, tinted `ink` (`setColorFilter`).
- `plain(ctx, iconRes, description, onClick)`.
- `soft(ctx, iconRes, description, onClick)`: the same 48 dp square holds a circle background `rounded(chip, chipBorder, DP_HAIRLINE, DP_R_FULL)` filling the whole 48 dp (this is the header toggle look: calm, soft border, NOT a harsh outline).
- `softText(ctx, text, description, onClick)`: as `soft` but a BODY medium text instead of an icon (used for the language toggle "A/अ").

## 6. Chip (class `Chip`)
Pill, minHeight `DP_TARGET`, horizontal padding `DP_SPACE_2`, text BODY medium, background `rounded(chip, chipBorder, DP_HAIRLINE, DP_R_FULL)`, text `ink`. Selected: background `rounded(chipOn, chipOnBorder, DP_HAIRLINE, DP_R_FULL)`, text `accent`. `setChipSelected(boolean)`; `setChecked` is NOT used. Optional count text after the label with a `DP_SPACE_HALF` gap.

## 7. Text inputs (classes `SearchField`, `TextField`)
These are the ONLY views with the stronger outline.
- Both: minHeight `DP_TARGET` (the EditText inside is also at least that), fill `field`, stroke `DP_HAIRLINE` `fieldBorder`; when focused the stroke becomes `DP_FOCUS` `accent`. Text BODY ink, hint BODY muted, `setTextCursorDrawable` is not needed.
- `SearchField`: radius `DP_R_FULL` (pill); leading `ic_search` icon 24 dp tinted `muted`; `DP_SPACE_1_5` gap; horizontal padding `DP_SPACE_2`. `editText()` returns the EditText; `setHint`.
- `TextField`: radius `DP_R2`; horizontal padding `DP_SPACE_2`; `editText()`; `setError(String)` shows a CAPTION line in `error` under the field (GONE when empty) and keeps the stroke `error` colour.

## 8. List card (class `ListCard`) - one document row
A horizontal `LinearLayout`, the whole card is the single clickable (the overflow button is a separate sibling, so it is not nested). minHeight `DP_CARD_MIN`, padding `DP_SPACE_1_5`, background as Card.
Left to right: thumbnail `DP_THUMB_W` x `DP_THUMB_H` (corner `DP_R1`, background `paper`, stroke `DP_HAIRLINE` `cardBorder`; with no bitmap it shows `ic_file` 24 dp tinted `muted` in the centre); `DP_SPACE_1_5` gap; a text column (weight 1: title BODY_STRONG `ink`, wraps; meta CAPTION `muted` `DP_SPACE_HALF` below, wraps; optional second CAPTION line); an `IconButton.plain(ic_more, "More actions")` at the end.
Selected state: background `rounded(selected, accent, DP_FOCUS, DP_R2)` and the thumbnail is replaced by a `ic_check` 24 dp tinted `accent` over the thumbnail (selection is never colour alone).
Gap between two cards: `DP_SPACE_1`.

## 9. Scan disc and bottom bar, top bar, sheet, dialog, snackbar
Specified in `M1_SPEC_NAV.md` (order 2). Not part of order 1.

## 10. The component gallery (debug only: `app/src/debug/java/org/scanwhirl/app/gallery/GalleryActivity.java`)
One scrolling screen, background `Ui.screenBackground()`, side padding `DP_INSET`, sections separated by `DP_SPACE_3`, section title SHEET_TITLE. Top row: the text "Component gallery" (TITLE, weight 1) and one `IconButton.soft` whose description is exactly `Switch to light theme` when the theme is dark and `Switch to dark theme` when it is light (icon `ic_sun` when dark, `ic_moon` when light). Tapping it calls `Theme.setMode(this, LIGHT or DARK)` and `recreate()`.
Sections and their exact content (fictional text only):
1. "Text styles": one line per role, sample text "Display 24", "Title 20", "Sheet title 18", "Body strong 15", "Body 14", "Caption 12", "Micro 11".
2. "Buttons": primary "Save"; primary with `ic_check` "Done"; primary disabled "Save"; secondary "Share"; secondary with `ic_share` "Share"; text "Keep editing"; danger "Delete". Each full width, `DP_SPACE_1` apart. Then one row with two buttons side by side: secondary "Save a copy", primary "Share PDF".
3. "Icon buttons": a row with `plain` back (description "Back"), search ("Search"), more ("More actions"), share ("Share"); a second row with `softText` "A/अ" (description "Change language") and `soft` for sun/moon is already in the top row, so here `soft` `ic_plus` ("Add").
4. "Chips": a row that wraps to a second line when it must (use a simple wrapping layout, no horizontal scroll): "All" selected with count 5, "Study" with count 1, "Receipts" with count 3, "+ New folder".
5. "Fields": `SearchField` hint "Search documents"; `SearchField` with the text "Physics"; `TextField` hint "e.g. 500" with `setError("Enter a whole number from 1 to 150,000.")`.
6. "List cards": "Rent receipt - October" / "1 page · 70 KB · 04/12/2026"; a long title "Admission form 2026-27 for the entrance test, first attempt, signed copy" / "3 pages · 1.1 MB · 03/12/2026"; a Hindi title "बिजली का बिल – नवंबर २०२६" / "1 page · 82 KB · 02/12/2026"; and one selected card "Physics notes - Chapter 4" / "2 pages · 148 KB · 01/12/2026".
No thumbnail bitmaps are loaded (cards show the file icon).
