# ScanWhirl 3
An Android document utility. Files are kept in the app's private storage until the user shares or exports a copy. No account, paywall, ads or internet permission.

This is the new native foundation, not the old release or an in-place upgrade. Current scope: camera to single-page PDF, photos to a multi-page PDF, intact PDF import, Library search, page preview, image-only compression with explicit keep, share, export and confirmed deletion. It does not yet promise the legacy OCR, editor, vault, crop/perspective correction, all translations or migration. See [engineering notes](docs/ENGINEERING.md) for quality gates.

Build using JDK 17, Gradle 8.14.3 and Android SDK 36: `gradle :app:assembleDebug`. The test build installs beside the production app as `com.scanwhirl.app.v3test`. It is signed by the Android debug key, never the production key.

New source is Apache-2.0 licensed; dependencies and their respective notices are listed in [Third-party notices](THIRD_PARTY.md). Original private archives, user documents, reference images and signing data are not distributed.
