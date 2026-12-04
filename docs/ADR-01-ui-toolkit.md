# ADR-01: UI toolkit for the ScanWhirl rebuild

Status: **APPROVED (owner, 2026-12-04): option A, Java + programmatic Views with a real ui/ component library.** The Compose spikes stay frozen as references; no spike code goes into the product. Written 2026-12-04 by the lead. Evidence: CI runs 47296360388 (untouched 3.0), 47304327951 (A), 47303374029 (B), repo `cybium/scanwhirl-3`, branches `m0/adr01-java`, `m0/adr01-compose`.

## Options
- **A. Java + programmatic Views** with a real `ui/` component library (what 3.0 already is).
- **B. Kotlin + Jetpack Compose**, own tokens and components, AndroidX only, no network permission.
Both spikes built the same gallery (8 components, Cyan Dark tokens, wrapping chips, real sheet and dialog, Hindi card from `values-hi`) with the same builder, tokens and rules, and the same CI harness (cold cache, ubuntu-latest, emulator 320x640 at 160 dpi, font scale 1.0 and 2.0).

## Measured (CI, not estimated)
| | untouched 3.0 | A: Java Views | B: Compose (a) |
|---|---|---|---|
| Release APK, R8, unsigned | 125 KB | **138 KB** | **1,116 KB** (about 8x A) |
| Debug APK | 2,480 KB | 2,514 KB | 11,345 KB |
| Cold debug build | 40 s | **60 s** | **97 s** |
| Cold release build | 14 s | 22 s | 62 s |
| 48 dp, from the UI dump (independent of toolkit) | - | 0 under 48 dp | 0 under 48 dp |
| 48 dp, app self-report | - | 1 small of 15 (both font scales) | 0 small of 16 |
| Clipped text, app self-report | - | 0 of 19 at 1.0, **1 of 19 at 2.0** | 0 of 22 at both |
| Hindi from `values-hi` | no Hindi | visible in frame | visible in frame |
| Forbidden-pattern scan on new code | - | 0 violations | 0 violations |
All gallery numbers describe a 20-element screen; the real app is larger. The release-APK gap is the Compose runtime plus Kotlin standard library and is roughly fixed, not per screen.

## Gate-ability (what a script can check without eyes)
- **48 dp and font scale:** both equal. The uiautomator dump gives every clickable's bounds in both toolkits; the 2.0 run is the same script. Sizes in `sp` come from one token file in both.
- **Clipping:** different. In A the check compares a TextView's layout with its box, so it also catches a parent that cuts the text; it fired once at 2.0 in this run (not yet investigated which label). In B the check reads `didOverflowWidth/Height` from the text layout, which does not see a parent that clips a fixed-height box (reasoning from the API, not measured). B reported 0 and **has no negative control**, so I cannot say its 0 means "none". A negative-control task (a deliberately clipped label must be reported) is the first gate task in M1 for either choice.
- **Self-report honesty:** both counters measure real sizes and add no padding to pass; neither is special-cased.
- Not measured: how the grep gate fares on Kotlin at scale; screenshot reviewers are toolkit-neutral.

## Recommendation: A (Java + programmatic Views), on the three criteria asked
Smaller APK (about 1 MB less), faster cold builds (37 s less debug, 40 s less release), and the clipping gate is stronger and already caught something. 48 dp and font scale are a tie. Open price of A: more hand-written layout code for the later editors; I did not measure that, and builder handling of A versus B is one sample each (n=1), so it is **not** part of this decision.

## Compose pricing, twice
**(a) Current toolchain (measured above).** AGP 8.11.1, compileSdk 36, Gradle 8.14.3 (CI), Kotlin 2.4.21, BOM 2026.05.00 = Compose 1.11.1 + material3 1.4.0, activity-compose 1.13.0. CI built and ran it. Cost: +978 KB release APK, +37 s cold debug build, the Kotlin plugin added to the project.
**(b) Newest Compose (not built; priced from official pages).** BOM 2026.12.00 = Compose 1.13.1, material3 1.5.0; every artifact needs **compileSdk 37** (aar metadata, minCompileSdkExtension 0). Per the official AGP page: API 37.0 needs **AGP 9.1.1 or newer** (API 37.1 would need 9.3.1), AGP 9.1 needs **Gradle 9.3.1 or newer** (AGP 9.5: Gradle 9.6.0). So (b) = raise compileSdk 36 to 37, AGP 8.11.1 to 9.1.1+, Gradle 8.14.3 to 9.3.1+ in `verify.yml` and `measure.yml`, add `platforms;android-37` to the CI Android SDK step, and re-run every gate. AGP 9 changes how the Kotlin plugin is applied; I did not check that and CI would show it. Extra cost on top of (a) is a toolchain migration with its own failure risk, for a Compose that is two minor versions newer; APK size effect of 1.13 vs 1.11 not measured.

## Versions: source and date (verified 2026-12-04)
| Item | Value | Source |
|---|---|---|
| Kotlin 2.4.21 | released 2026-10-08, line supported to 2027-12-03 | kotlinlang.org/docs/releases.html |
| Kotlin 2.5.0 | released 2026-12-02: not used (2 days old) | same page |
| Compose BOM 2026.05.00 | pom dated 2026-05-06; ui/foundation/runtime 1.11.1, material3 1.4.0; minCompileSdk 35 | dl.google.com/android/maven2 `compose-bom` pom + `ui-android` aar-metadata |
| Compose BOM 2026.11.01 | pom 2026-11-19; Compose 1.13.0; **minCompileSdk 37**: not usable here | same |
| Compose BOM 2026.12.00 | pom 2026-12-02; Compose 1.13.1, material3 1.5.0; minCompileSdk 37 | same; official release page lists 1.13.1 as stable, 2026-12-02 |
| activity-compose 1.13.0 | 2026-03-11; minCompileSdk 36 | Google Maven aar-metadata |
| AGP 8.11.1 / compileSdk 36 | unchanged (36 needs AGP 8.9.1+) | developer.android.com/build/releases/about-agp |
| Latest AGP seen | 9.5 documented as current; 9.6.0-alpha08 on Maven | same + Maven metadata |
Correction to the earlier assumption: the Compose 1.13 artifacts require compileSdk **37.0**, not 37.1; AGP 9.2 is not the stated minimum (9.1.1 is). The 37.1 / AGP 9.3.1 figure applies only if we choose to compile against 37.1.

## Not verified / limits
Spikes are throw-away, unreviewed builder output, never merged. Harness screenshots show only the first screen of the gallery (sheet, dialog and bottom nav were measured by the self-report, not seen). Which element A's 2.0 report flags is unknown. Release sizes use R8 on the spike only. Nothing was run on a phone.

## Decision
Owner approved A on 2026-12-04. Next: S3 gate-first tooling, then M0/M1.
