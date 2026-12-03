# Gates before a production release

## Preserve existing documents
Do not ship an in-place update until the Library recognizes or safely migrates legacy data. Legacy regular documents live in nested per-document directories; the v3 index accepts top-level PDFs. Test discovery and export with synthetic old data: duplicate names, an unavailable or interrupted item, and byte-for-byte preserved originals. Keep the old files untouched until success is confirmed; demonstrate repeatable retry without duplicate imports. Do not auto-expose private, vaulted, locked, or encrypted data. Verify those flows separately. If a separate production application ID is chosen, document the export/import bridge instead.

## Verify on a real phone
Exercise camera capture, orientation and readability, cancellations and failures, import of photos, large text and TalkBack. Use fictional documents and inspect each result, including multi-page output. Ask whether the launch scope needs any missing legacy workflows; no blanket feature-parity claim.

## Verify the Play candidate
Use the exact release candidate for listing screenshots and privacy/SDK review. Verify eligibility and closed-testing status in Play Console rather than inferring a date from email. A debug APK and passing emulator do not imply Play approval. No production signing or upload is part of this test handoff.
