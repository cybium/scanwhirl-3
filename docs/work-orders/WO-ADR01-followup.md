# WO-ADR01-followup: two small corrections to the gallery spike (you are on a spike branch; same rules as before)

Read `docs/work-orders/WO-ADR01-common.md` and your toolkit file again if needed. Do only the items below that are marked for your toolkit.

## 1. Hindi sample must come from a real `values-hi` resource (both toolkits)
- Remove the Devanagari string from `app/src/main/res/values/strings_gallery.xml`. In that default file the key `gallery_card_hindi_name` gets a plain English placeholder value ("Electricity bill - November (Hindi sample)").
- Create `app/src/main/res/values-hi/strings_gallery.xml` with the same key and the value `बिजली का बिल – नवंबर २०२६`.
- The gallery must show this card's name by resolving the string through a Hindi-locale context: build `Context hi = createConfigurationContext(config)` where `config` is a copy of `getResources().getConfiguration()` with `setLocale(new Locale("hi","IN"))`, then call `hi.getString(R.string.gallery_card_hindi_name)`. Do this in one small helper (Kotlin: a function) so it is reused for any later Hindi string. Do not hard-code Devanagari anywhere in code.

## 2. Compose spike only (toolkit B): change the BOM
- In `app/build.gradle` replace the Compose BOM `2026.11.01` with `2026.05.00` and change nothing else about versions. Reason: 2026.11.01 needs compileSdk 37 and AGP 9.1.1 or newer; this repo is AGP 8.11.1 / compileSdk 36. Do not raise compileSdk or AGP.
- Update any code that needs it to compile against Compose 1.11.1 / material3 1.4.0; list every API you were unsure about under `UNSURE:`.

## Report
Same format as before. Do not write "done" or "works".
