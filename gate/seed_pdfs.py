#!/usr/bin/env python3
"""gate/seed_pdfs.py - LEAD-OWNED. Makes the fictional PDF files the device run puts into the app's library. Nothing real, nothing downloaded:
every byte comes from this script (plain pages of text, one noisy scan so that a compress run really shrinks it, one broken file).

  python -I gate/seed_pdfs.py OUTDIR      writes the files and prints "<seed-set> <file name>" lines
Seed sets: docs (3 small PDFs: ordinary name, long name, Hindi name), big (one large scanned-looking PDF), broken (a file that is not a PDF).
"""
import os
import random
import sys
import zlib


def _pdf(objects):
    out = bytearray(b"%PDF-1.4\n")
    offs = []
    for i, body in enumerate(objects, start=1):
        offs.append(len(out))
        out += f"{i} 0 obj\n".encode() + body + b"\nendobj\n"
    x = len(out)
    out += f"xref\n0 {len(objects) + 1}\n0000000000 65535 f \n".encode()
    for o in offs:
        out += f"{o:010d} 00000 n \n".encode()
    out += f"trailer\n<< /Size {len(objects) + 1} /Root 1 0 R >>\nstartxref\n{x}\n%%EOF\n".encode()
    return bytes(out)


def text_pdf(lines, pages=2):
    objs = [b"<< /Type /Catalog /Pages 2 0 R >>", None, b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>"]
    kids = []
    for p in range(pages):
        content = "BT /F1 18 Tf 60 760 Td 24 TL\n" + "".join(f"({l.replace('(', ' ').replace(')', ' ')} - page {p + 1}) Tj T*\n" for l in lines) + "ET"
        cid = len(objs) + 2
        objs.append(f"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 3 0 R >> >> /Contents {cid} 0 R >>".encode())
        objs.append(f"<< /Length {len(content)} >>\nstream\n{content}\nendstream".encode())
        kids.append(f"{len(objs) - 1} 0 R")
    objs[1] = f"<< /Type /Pages /Kids [{' '.join(kids)}] /Count {pages} >>".encode()
    return _pdf(objs)


def scan_pdf(pages=2, w=800, h=1100, seed=7):
    """Pages that are one big picture each (smooth shapes plus noise), stored without lossy compression: big, and it compresses a lot."""
    rnd = random.Random(seed)
    objs = [b"<< /Type /Catalog /Pages 2 0 R >>", None]
    kids = []
    for p in range(pages):
        rows = bytearray()
        for y in range(h):
            row = bytearray()
            for x in range(w):
                base = 180 + (x * 40 // w) - (y * 30 // h)
                ink = 60 if (80 < y % 140 < 90 and 60 < x < w - 60) else 0
                n = rnd.randint(-45, 45)
                v = max(0, min(255, base - ink + n))
                row += bytes((v, v, max(0, v - 10)))
            rows += row
        data = zlib.compress(bytes(rows), 1)
        img_id = len(objs) + 1
        objs.append(f"<< /Type /XObject /Subtype /Image /Width {w} /Height {h} /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /FlateDecode /Length {len(data)} >>\nstream\n".encode() + data + b"\nendstream")
        content = f"q 595 0 0 842 0 0 cm /Im1 Do Q"
        objs.append(f"<< /Length {len(content)} >>\nstream\n{content}\nendstream".encode())
        objs.append(f"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /XObject << /Im1 {img_id} 0 R >> >> /Contents {img_id + 1} 0 R >>".encode())
        kids.append(f"{len(objs)} 0 R")
    objs[1] = f"<< /Type /Pages /Kids [{' '.join(kids)}] /Count {pages} >>".encode()
    return _pdf(objs)


def build(outdir):
    os.makedirs(outdir, exist_ok=True)
    made = []
    docs = {
        "Electricity bill - November.pdf": ["Electricity bill", "Consumer: Asha Verma (fictional)", "Amount due: 1,240"],
        "Admission form 2026-27 for the entrance examination and counselling round.pdf": ["Admission form 2026-27", "Candidate: Rohan Mehta (fictional)", "Category: General"],
        "बिजली का बिल – नवंबर २०२६.pdf": ["Hindi file name sample", "Fictional bill", "Amount due: 980"],
    }
    for name, lines in docs.items():
        open(os.path.join(outdir, name), "wb").write(text_pdf(lines))
        made.append(("docs", name))
    open(os.path.join(outdir, "Scan 2026-12-04 1000.pdf"), "wb").write(scan_pdf())
    made.append(("big", "Scan 2026-12-04 1000.pdf"))
    junk = random.Random(3).randbytes(6000)
    open(os.path.join(outdir, "Damaged file.pdf"), "wb").write(b"%PDF-1.4\n" + junk)
    made.append(("broken", "Damaged file.pdf"))
    return made


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit("usage: seed_pdfs.py OUTDIR")
    for s, n in build(sys.argv[1]):
        print(s, ascii(n))
