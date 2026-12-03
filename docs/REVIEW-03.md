# Review 3: private debug handoff

- Exact Android artifact: commit 8cdfaaca98f77ced0c3df5da5ac08094d0d81061, [run 47059597555](https://github.com/cybium/scanwhirl-3/actions/runs/47059597555).
- Three complete visual reviews: 8 + 8 + 11 captures. Reviewed light and dark, the narrow portrait layout, 200% text, and actual landscape. The final pass shows the page and pager entirely in view in landscape. The portrait viewer's secondary actions may still require scrolling.
- The emulator tested the real open and save pickers with matching file bytes. It also exercised both compression outcomes. A 1 kB target did not save until Keep this copy was selected. A fictional two-page PDF reached 175,339 bytes against 300 kB with the original unchanged; page two rendered after opening the saved result.
- Final file: 2,539,334 bytes; SHA-256 09609DE085C0DCA8A2C6CF84754746D932B4B3C861AFE60BD0924BA2164C0E1C. Package com.scanwhirl.app.v3test and Android Debug certificate confirmed. The APK was delivered privately to the owner's Windows PC; no plaintext APK was published by CI.
- This is a side-by-side test build, not a production upgrade or a Play release. See [release gates](RELEASE_GATES.md).
