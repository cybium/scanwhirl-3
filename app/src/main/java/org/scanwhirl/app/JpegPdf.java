package org.scanwhirl.app;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Small image-only PDF writer. One JPEG is held in memory at a time by callers. */
final class JpegPdf implements Closeable {
    private final OutputStream out;
    private final List<Long> offsets = new ArrayList<>();
    private final List<Integer> pages = new ArrayList<>();
    private long written;
    private boolean closed;

    JpegPdf(OutputStream out) throws IOException {
        this.out = out;
        offsets.add(0L); offsets.add(0L); offsets.add(0L);
        ascii("%PDF-1.4\n");
        bytes(new byte[]{'%',(byte)226,(byte)227,(byte)207,(byte)211,'\n'});
    }

    void page(byte[] jpeg, int pixelsW, int pixelsH, int pointsW, int pointsH, float fit) throws IOException {
        if (closed || pixelsW < 1 || pixelsH < 1 || pointsW < 1 || pointsH < 1 ||
                jpeg.length < 4 || (jpeg[0]&255) != 255 || (jpeg[1]&255) != 216 ||
                !Float.isFinite(fit) || fit <= 0 || fit > 1) throw new IOException("Invalid image page");
        int n = offsets.size();
        begin(n);
        ascii("<< /Type /XObject /Subtype /Image /Width " + pixelsW + " /Height " + pixelsH +
                " /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length " + jpeg.length + " >>\nstream\n");
        bytes(jpeg); ascii("\nendstream\nendobj\n");
        float scale = Math.min((float)pointsW / pixelsW, (float)pointsH / pixelsH) * fit;
        float w = pixelsW * scale, h = pixelsH * scale;
        String paint = String.format(Locale.ROOT, "q %.4f 0 0 %.4f %.4f %.4f cm /Image Do Q\n",
                w, h, (pointsW - w) / 2, (pointsH - h) / 2);
        begin(n+1);
        ascii("<< /Length " + paint.length() + " >>\nstream\n" + paint + "endstream\nendobj\n");
        begin(n+2);
        ascii("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + pointsW + " " + pointsH +
                "] /Resources << /XObject << /Image " + n + " 0 R >> >> /Contents " + (n+1) + " 0 R >>\nendobj\n");
        pages.add(n+2);
    }

    void finish() throws IOException {
        if (closed || pages.isEmpty()) throw new IOException("PDF has no pages");
        begin(1); ascii("<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");
        begin(2); ascii("<< /Type /Pages /Count " + pages.size() + " /Kids [");
        for (int page : pages) ascii(page + " 0 R ");
        ascii("] >>\nendobj\n");
        long xref = written;
        ascii("xref\n0 " + offsets.size() + "\n0000000000 65535 f \n");
        for (int i=1;i<offsets.size();i++) ascii(String.format(Locale.ROOT,"%010d 00000 n \n",offsets.get(i)));
        ascii("trailer\n<< /Size " + offsets.size() + " /Root 1 0 R >>\nstartxref\n" + xref + "\n%%EOF\n");
        out.flush();
    }

    private void begin(int i) throws IOException {
        while (offsets.size() <= i) offsets.add(0L);
        offsets.set(i, written); ascii(i+" 0 obj\n");
    }
    private void ascii(String s) throws IOException { bytes(s.getBytes(StandardCharsets.US_ASCII)); }
    private void bytes(byte[] data) throws IOException { out.write(data); written += data.length; }
    @Override public void close() throws IOException { if (!closed) { closed=true; out.close(); } }
}
