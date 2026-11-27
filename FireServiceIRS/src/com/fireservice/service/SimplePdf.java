package com.fireservice.service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A very small PDF writer (A4, Helvetica text, rectangles and JPEG pictures), so reports can be saved
 * as real PDF files without any extra library. It only supports what the incident report needs.
 */
public final class SimplePdf {
    private static final float W = 595f, H = 842f, MARGIN = 50f, BOTTOM = 60f;
    private static final Charset WIN = Charset.forName("windows-1252");

    /** Helvetica glyph widths for characters 32..126, in 1/1000 em. */
    private static final int[] WIDTHS = {
            278, 278, 355, 556, 556, 889, 667, 191, 333, 333, 389, 584, 278, 333, 278, 278,
            556, 556, 556, 556, 556, 556, 556, 556, 556, 556, 278, 278, 584, 584, 584, 556,
            1015, 667, 667, 722, 722, 667, 611, 778, 722, 278, 500, 667, 556, 833, 722, 778,
            667, 778, 722, 667, 611, 722, 667, 944, 667, 667, 611, 278, 278, 278, 469, 556,
            333, 556, 556, 500, 556, 556, 278, 556, 556, 222, 222, 500, 222, 833, 556, 556,
            556, 556, 333, 500, 278, 556, 500, 722, 500, 500, 500, 334, 260, 334, 584};

    private final List<StringBuilder> pages = new ArrayList<>();
    private final List<List<Integer>> pageImages = new ArrayList<>();
    private final List<byte[]> jpegs = new ArrayList<>();
    private final List<int[]> jpegSizes = new ArrayList<>();
    private StringBuilder page;
    private List<Integer> pageImg;
    private float y;   // distance from the top of the page

    public SimplePdf() {
        newPage();
    }

    // ------------------------------------------------------------ layout

    private void newPage() {
        page = new StringBuilder();
        pageImg = new ArrayList<>();
        pages.add(page);
        pageImages.add(pageImg);
        y = MARGIN;
    }

    private void ensure(float height) {
        if (y + height > H - BOTTOM) newPage();
    }

    public void gap(float points) {
        y += points;
    }

    /** Red band across the top of the first page. */
    public void banner(String text, String right) {
        fillRect(0, 0, W, 54, 0.78f, 0.16f, 0.16f);
        drawText(MARGIN, 34, text, 15, true, 1, 1, 1);
        drawText(W - MARGIN - width(right, 10, false), 34, right, 10, false, 1, 0.9f, 0.9f);
        y = 54 + 26;
    }

    public void title(String text) {
        for (String line : wrap(text, W - 2 * MARGIN, 20, true)) {
            ensure(26);
            drawText(MARGIN, y + 18, line, 20, true, 0.1f, 0.11f, 0.14f);
            y += 26;
        }
        y += 2;
    }

    public void subtitle(String text) {
        ensure(18);
        drawText(MARGIN, y + 11, text, 11, false, 0.4f, 0.4f, 0.4f);
        y += 18;
    }

    public void section(String text) {
        ensure(40);
        y += 12;
        drawText(MARGIN, y + 12, text.toUpperCase(Locale.ROOT), 11, true, 0.78f, 0.16f, 0.16f);
        y += 18;
        fillRect(MARGIN, y, W - 2 * MARGIN, 1.2f, 0.78f, 0.16f, 0.16f);
        y += 8;
    }

    /** A label in the left column and (wrapped) text in the right. */
    public void row(String label, String value) {
        float labelW = 120, gapW = 10;
        float valueX = MARGIN + labelW + gapW, valueW = W - MARGIN - valueX;
        List<String> lines = wrap(value == null || value.isBlank() ? "-" : value, valueW, 10, false);
        List<String> labels = wrap(label, labelW, 10, true);
        int n = Math.max(lines.size(), labels.size());
        int i = 0;
        while (i < n) {
            ensure(14);
            if (i < labels.size()) drawText(MARGIN, y + 10, labels.get(i), 10, true, 0.3f, 0.3f, 0.3f);
            if (i < lines.size()) drawText(valueX, y + 10, lines.get(i), 10, false, 0.1f, 0.11f, 0.14f);
            y += 14;
            i++;
        }
        y += 3;
    }

    /** Places a picture, scaled to fit inside the box, with its top-left at (x, current y). Returns the height used. */
    public float image(BufferedImage img, float x, float maxW, float maxH) throws IOException {
        float k = Math.min(maxW / img.getWidth(), maxH / img.getHeight());
        float w = img.getWidth() * k, h = img.getHeight() * k;
        ensure(h);
        BufferedImage rgb = PhotoStore.scaled(img, 1200);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        if (!ImageIO.write(rgb, "jpg", bos)) throw new IOException("Could not encode a picture for the PDF.");
        jpegs.add(bos.toByteArray());
        jpegSizes.add(new int[]{rgb.getWidth(), rgb.getHeight()});
        int idx = jpegs.size() - 1;
        pageImg.add(idx);
        page.append(String.format(Locale.ROOT, "q %.2f 0 0 %.2f %.2f %.2f cm /Im%d Do Q\n", w, h, x, H - y - h, idx));
        return h;
    }

    public float y() { return y; }
    public void setY(float newY) { y = newY; }
    public float usableBottom() { return H - BOTTOM; }
    public float margin() { return MARGIN; }
    public float contentWidth() { return W - 2 * MARGIN; }
    public void startNewPageIfNeeded(float height) { ensure(height); }

    // --------------------------------------------------------------- text

    private static float width(String s, float size, boolean bold) {
        float w = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            w += (c >= 32 && c <= 126) ? WIDTHS[c - 32] : 556;
        }
        return w * size / 1000f * (bold ? 1.08f : 1f);
    }

    private static List<String> wrap(String text, float maxWidth, float size, boolean bold) {
        List<String> out = new ArrayList<>();
        for (String para : text.replace("\r", "").split("\n", -1)) {
            StringBuilder line = new StringBuilder();
            for (String word : para.split(" ")) {
                // break words that are too long for a whole line (addresses, links)
                while (width(word, size, bold) > maxWidth) {
                    int cut = 1;
                    while (cut < word.length() && width(word.substring(0, cut + 1), size, bold) <= maxWidth) cut++;
                    if (line.length() > 0) { out.add(line.toString()); line.setLength(0); }
                    out.add(word.substring(0, cut));
                    word = word.substring(cut);
                }
                String trial = line.length() == 0 ? word : line + " " + word;
                if (line.length() > 0 && width(trial, size, bold) > maxWidth) {
                    out.add(line.toString());
                    line = new StringBuilder(word);
                } else {
                    line = new StringBuilder(trial);
                }
            }
            out.add(line.toString());
        }
        return out;
    }

    private void drawText(float x, float yBaselineFromTop, String text, float size, boolean bold, float r, float g, float b) {
        page.append(String.format(Locale.ROOT, "BT %.3f %.3f %.3f rg /%s %.1f Tf %.2f %.2f Td (%s) Tj ET\n",
                r, g, b, bold ? "F2" : "F1", size, x, H - yBaselineFromTop, escape(text)));
    }

    private void fillRect(float x, float yTop, float w, float h, float r, float g, float b) {
        page.append(String.format(Locale.ROOT, "%.3f %.3f %.3f rg %.2f %.2f %.2f %.2f re f\n", r, g, b, x, H - yTop - h, w, h));
    }

    private static String escape(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' || c == '(' || c == ')') sb.append('\\').append(c);
            else if (c == '\t') sb.append(' ');
            else if (c < 32) { /* skip control characters */ }
            else sb.append(c);
        }
        return sb.toString();
    }

    // --------------------------------------------------------------- save

    public void save(Path file, String footerText) throws IOException {
        int total = pages.size();
        for (int p = 0; p < total; p++) {
            StringBuilder saved = page;
            page = pages.get(p);
            fillRect(MARGIN, H - 42, W - 2 * MARGIN, 0.6f, 0.75f, 0.75f, 0.75f);
            drawText(MARGIN, H - 28, footerText, 8, false, 0.45f, 0.45f, 0.45f);
            String pn = "Page " + (p + 1) + " of " + total;
            drawText(W - MARGIN - width(pn, 8, false), H - 28, pn, 8, false, 0.45f, 0.45f, 0.45f);
            page = saved;
        }

        // object numbers: 1 catalog, 2 pages, 3 and 4 fonts, then pictures, then (content, page) pairs
        int firstImage = 5;
        int firstPage = firstImage + jpegs.size();
        List<byte[]> objs = new ArrayList<>();
        StringBuilder kids = new StringBuilder();
        for (int p = 0; p < total; p++) kids.append(firstPage + p * 2 + 1).append(" 0 R ");
        objs.add(ascii("<< /Type /Catalog /Pages 2 0 R >>"));
        objs.add(ascii("<< /Type /Pages /Kids [" + kids + "] /Count " + total + " >>"));
        objs.add(ascii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>"));
        objs.add(ascii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>"));
        for (int i = 0; i < jpegs.size(); i++) {
            byte[] data = jpegs.get(i);
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            o.write(ascii("<< /Type /XObject /Subtype /Image /Width " + jpegSizes.get(i)[0] + " /Height " + jpegSizes.get(i)[1]
                    + " /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length " + data.length + " >>\nstream\n"));
            o.write(data);
            o.write(ascii("\nendstream"));
            objs.add(o.toByteArray());
        }
        for (int p = 0; p < total; p++) {
            byte[] content = pages.get(p).toString().getBytes(WIN);
            ByteArrayOutputStream c = new ByteArrayOutputStream();
            c.write(ascii("<< /Length " + content.length + " >>\nstream\n"));
            c.write(content);
            c.write(ascii("\nendstream"));
            objs.add(c.toByteArray());
            StringBuilder xobj = new StringBuilder();
            for (int idx : pageImages.get(p)) xobj.append("/Im").append(idx).append(' ').append(firstImage + idx).append(" 0 R ");
            objs.add(ascii("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + (int) W + " " + (int) H + "] /Contents "
                    + (firstPage + p * 2) + " 0 R /Resources << /Font << /F1 3 0 R /F2 4 0 R >> /XObject << " + xobj + ">> >> >>"));
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(ascii("%PDF-1.4\n"));
        out.write(new byte[]{'%', (byte) 0xE2, (byte) 0xE3, (byte) 0xCF, (byte) 0xD3, '\n'});
        int[] offsets = new int[objs.size()];
        for (int i = 0; i < objs.size(); i++) {
            offsets[i] = out.size();
            out.write(ascii((i + 1) + " 0 obj\n"));
            out.write(objs.get(i));
            out.write(ascii("\nendobj\n"));
        }
        int xref = out.size();
        StringBuilder x = new StringBuilder("xref\n0 " + (objs.size() + 1) + "\n0000000000 65535 f \n");
        for (int off : offsets) x.append(String.format(Locale.ROOT, "%010d 00000 n \n", off));
        x.append("trailer\n<< /Size ").append(objs.size() + 1).append(" /Root 1 0 R >>\nstartxref\n").append(xref).append("\n%%EOF\n");
        out.write(ascii(x.toString()));

        Files.createDirectories(file.toAbsolutePath().getParent());
        try (OutputStream os = Files.newOutputStream(file)) {
            out.writeTo(os);
        }
    }

    private static byte[] ascii(String s) {
        return s.getBytes(java.nio.charset.StandardCharsets.ISO_8859_1);
    }
}
