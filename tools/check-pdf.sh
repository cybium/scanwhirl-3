#!/usr/bin/env bash
set -euo pipefail
dir="$(mktemp -d)"
trap 'rm -rf "$dir"' EXIT
javac -d "$dir" app/src/main/java/org/scanwhirl/app/JpegPdf.java tools/PdfFixture.java
java -cp "$dir" org.scanwhirl.app.PdfFixture "$dir/practice.pdf"
pdfinfo "$dir/practice.pdf" | grep -Eq '^Pages: +2$'
pdftoppm -f 1 -l 1 -scale-to 360 -png "$dir/practice.pdf" "$dir/page"
test -s "$dir/page-1.png"
if [[ $# == 1 ]]; then cp "$dir/practice.pdf" "$1"; fi
echo 'PDF writer: 2 pages, readable xref, first page renders'
