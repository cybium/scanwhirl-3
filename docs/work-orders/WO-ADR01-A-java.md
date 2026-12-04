# WO-ADR01-A: toolkit A = Java + programmatic Views (branch m0/adr01-java)

Read `docs/work-orders/WO-ADR01-common.md` first. This file adds the toolkit rules.

- Language: Java 17 only. No Kotlin, no XML layouts for the gallery itself (programmatic views, as the existing `MainActivity.java` does). Vector drawable XML for icons is allowed.
- Dependencies: no new ones. You have `androidx.activity`, `androidx.core`, `androidx.exifinterface` and the platform SDK. No Material Components, no AppCompat.
- Token file: `app/src/main/java/org/scanwhirl/app/ui/Tokens.java`. It holds `static final` constants (`COLOR_*` as int, `SP_*` and `DP_*` as float) and ONE helper that converts dp to px using the display density; no other file may do density maths.
- Component library: package `org.scanwhirl.app.ui`, one class per component (TopBar, PrimaryButton, SecondaryButton, Chip, ListCard, BottomSheet, ConfirmDialog, BottomNav) plus a small `Text` helper that applies size from SP tokens with `TypedValue.COMPLEX_UNIT_SP` (this call lives in `Tokens.java` or a helper that takes an SP_ constant; never a number).
- Wrapping chip row: write a small FlowLayout view (no maxLines). Modal sheet and dialog: use `android.app.Dialog` with a window gravity of bottom for the sheet; the dialog can be `android.app.Dialog` too. Both must respect Back and scrim tap.
- Do NOT modify `MainActivity.java`, `Documents.java` or `JpegPdf.java`. The only existing file you may modify is `app/src/main/AndroidManifest.xml` (add the gallery activity). Your new files go under `app/src/main/`.
- Self-report counting: a TextView counts as clipped when its Layout reports ellipsized characters or when `layout.getHeight()` exceeds the view's height minus padding, or when any line's width exceeds the view's content width. A view counts as a small target when it is clickable and its measured width or height in dp is below DP_TOUCH.
- `app/build.gradle`: do not change it. The measuring harness applies minification itself.
- Manifest: `app/src/main/AndroidManifest.xml` declares `<activity android:name="org.scanwhirl.app.GalleryActivity" android:exported="true"/>` (an Activity class in the package `org.scanwhirl.app`).
