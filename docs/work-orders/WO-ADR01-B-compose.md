# WO-ADR01-B: toolkit B = Kotlin + Jetpack Compose (branch m0/adr01-compose)

Read `docs/work-orders/WO-ADR01-common.md` first. This file adds the toolkit rules.

- Language for the gallery: Kotlin, new files under `app/src/main/java/` (Kotlin and Java coexist in the module). The existing Java files stay exactly as they are (do not touch them). Existing file you may modify: `app/src/main/AndroidManifest.xml` (add the gallery activity).
- Pinned versions chosen by the lead from the public Maven metadata (do not change them; if one does not work, STOP and report the exact conflict as `UNSURE:`):
  - Kotlin Gradle plugin `org.jetbrains.kotlin.android` 2.4.21 and Compose compiler plugin `org.jetbrains.kotlin.plugin.compose` 2.4.21 (same version).
  - Android Gradle Plugin stays 8.11.1 (already in `app/build.gradle`). Gradle stays 8.14.3 (CI).
  - Compose BOM `androidx.compose:compose-bom:2026.11.01`. Libraries from it: `androidx.compose.ui:ui`, `androidx.compose.foundation:foundation`, `androidx.compose.runtime:runtime`, and `androidx.compose.material3:material3` ONLY to get `ModalBottomSheet`/`BasicAlertDialog` behaviour; wrap them in the app's own components with the app's own tokens. No MaterialTheme colours or typography may be visible.
  - `androidx.activity:activity-compose:1.13.0`.
  - Plugins go in the `plugins { }` block of `app/build.gradle` with explicit versions, like the AGP line already does (the repositories are already declared in `settings.gradle`). Set `buildFeatures { compose true }` only if the Compose compiler plugin needs it in this AGP version. Set the Kotlin JVM target to 17.
- Also allowed: `app/build.gradle` (plugins, kotlin options, dependencies). Use `implementation` for the Compose libraries (as the real product would), so the lead can measure their cost in the minified release APK.
- Token file: `app/src/main/java/org/scanwhirl/app/ui/Tokens.kt` (an `object Tokens` with `val COLOR_*` as `Color`, `val SP_*` as `TextUnit`, `val DP_*` as `Dp`). Numbers like `16.dp` and `14.sp` may appear only here.
- Component library: package `org.scanwhirl.app.ui`, one composable per component (TopBar, PrimaryButton, SecondaryButton, Chip, ListCard, BottomSheet, ConfirmDialog, BottomNav). Wrapping chip row: `FlowRow` from foundation. No `maxLines`, no `TextOverflow`, no `softWrap = false`.
- Self-report counting: wrap every text in the app's own `AppText` composable that passes `onTextLayout` and counts `didOverflowWidth || didOverflowHeight` or `hasVisualOverflow`; count clickable elements via the app's own `Modifier.appClickable` wrapper, which records the measured size in dp (use `onSizeChanged`) and flags anything below DP_TOUCH. Log with `Log.i("SW_CLIP", ...)` and `Log.i("SW_TARGET", ...)`. Do not add `minimumInteractiveComponentSize`-style padding to make the counter lie; the actual size is what is measured, but every real control must in fact be at least 48 dp.
- Activity: `org.scanwhirl.app.GalleryActivity` (Kotlin, `ComponentActivity`), declared in `app/src/main/AndroidManifest.xml` with `android:exported="true"`. It must use edge-to-edge-safe insets (content not under the status/navigation bars).
