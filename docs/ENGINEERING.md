# ScanWhirl 3.0 engineering
One integrator owns the source of truth. Reviewers may suggest changes; they do not edit shared branches or change assertions to get green. Keep original source and historical tests in their private, untouched archives.

## Why restart
The old source had separate full, release and two-emulator lanes, repeated build and lint work, and automated test reruns. The Nov 30 gate reported 4,274 passing tests while the release handoff still had UI clipping and an unresolved rotation check. Those are distinct types of evidence, not interchangeable. The v3 pipeline builds one debug artifact and hands that exact APK to device checks. No signing secrets or production publishing exist in this repository.

## Acceptance
- A result is not complete until a user can open, find, and export it. Every destructive or lossy transition has an explicit choice. A missed compression target never saves until Keep this copy is chosen.
- Test broken, canceled and oversized inputs; confirm the original survives compression, deletion confirmation and failed writes. Exercise the system picker and saving on an emulator.
- Capture and inspect real Android screens at small and ordinary widths, light/dark, large text, and portrait/landscape. Log each pass and fix; don't substitute a browser frame for native evidence.
- Verify accessibility labels and touch targets, no clipped elements, no fake actions, no paid flows, no network permission, and no source rights or secrets surprises.
- Only hand over a debug-signed, side-by-side test APK once evidence passes. The Play listing, production signing, and release rollout are separate.
