package util;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A tiny, dependency-free PDF writer (A4, built-in Helvetica / Helvetica-Bold fonts).
 *
 * It only supports what the attendance report needs: text, rectangles, lines and pie wedges,
 * on any number of pages. No jar has to be added to WEB-INF/lib.
 *
 * Coordinates are PDF points with the origin at the BOTTOM-LEFT of the page (y grows upwards).
 * Text is written in the Windows-1252 character set; characters outside it (for example Chinese
 * or Arabic names) cannot be shown with the built-in fonts and are replaced by '?'.
 */
public class PdfWriter {

    public static final float PAGE_W = 595.28f;
    public static final float PAGE_H = 841.89f;

    private static final Charset WIN1252 = Charset.forName("windows-1252");

    // Glyph widths (1/1000 em) for ASCII 32..126, from the standard Helvetica font metrics.
    private static final int[] HELV = {
        278, 278, 355, 556, 556, 889, 667, 191, 333, 333, 389, 584, 278, 333, 278, 278,
        556, 556, 556, 556, 556, 556, 556, 556, 556, 556, 278, 278, 584, 584, 584, 556,
        1015, 667, 667, 722, 722, 667, 611, 778, 722, 278, 500, 667, 556, 833, 722, 778,
        667, 778, 722, 667, 611, 722, 667, 944, 667, 667, 611, 278, 278, 278, 469, 556,
        333, 556, 556, 500, 556, 556, 278, 556, 556, 222, 222, 500, 222, 833, 556, 556,
        556, 556, 333, 500, 278, 556, 500, 722, 500, 500, 500, 334, 260, 334, 584
    };
    private static final int[] HELV_BOLD = {
        278, 333, 474, 556, 556, 889, 722, 238, 333, 333, 389, 584, 278, 333, 278, 278,
        556, 556, 556, 556, 556, 556, 556, 556, 556, 556, 333, 333, 584, 584, 584, 611,
        975, 722, 722, 722, 722, 667, 611, 778, 722, 278, 556, 722, 611, 833, 722, 778,
        667, 778, 722, 667, 611, 722, 667, 944, 667, 667, 611, 333, 278, 333, 584, 556,
        333, 556, 611, 556, 611, 556, 333, 611, 611, 278, 278, 556, 278, 889, 611, 611,
        611, 611, 389, 556, 333, 611, 556, 778, 556, 556, 500, 389, 280, 389, 584
    };

    private final List<StringBuilder> pages = new ArrayList<>();
    private final List<float[]> sizes = new ArrayList<>();
    private int curIndex;
    private StringBuilder cur;
    private String title = "Report";

    public void setTitle(String title) {
        this.title = title == null ? "Report" : title;
    }

    // ------------------------------------------------------------------ pages

    /** Adds an A4 portrait page and makes it the current one. */
    public void newPage() {
        newPage(PAGE_W, PAGE_H);
    }

    /** Adds a page of any size (e.g. newPage(PAGE_H, PAGE_W) for A4 landscape). */
    public void newPage(float width, float height) {
        cur = new StringBuilder();
        pages.add(cur);
        sizes.add(new float[]{width, height});
        curIndex = pages.size() - 1;
    }

    /** Width of the current page. */
    public float currentWidth() {
        return sizes.get(curIndex)[0];
    }

    /** Height of the current page. */
    public float currentHeight() {
        return sizes.get(curIndex)[1];
    }

    public int pageCount() {
        return pages.size();
    }

    /** Switch drawing to an already created page (0-based), e.g. to add page footers at the end. */
    public void gotoPage(int index) {
        cur = pages.get(index);
        curIndex = index;
    }

    // ------------------------------------------------------------------ drawing

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    public void fillColor(float r, float g, float b) {
        cur.append(f(r)).append(' ').append(f(g)).append(' ').append(f(b)).append(" rg\n");
    }

    public void strokeColor(float r, float g, float b) {
        cur.append(f(r)).append(' ').append(f(g)).append(' ').append(f(b)).append(" RG\n");
    }

    public void fillRect(float x, float y, float w, float h) {
        cur.append(f(x)).append(' ').append(f(y)).append(' ')
                .append(f(w)).append(' ').append(f(h)).append(" re f\n");
    }

    public void line(float x1, float y1, float x2, float y2, float width) {
        cur.append(f(width)).append(" w ")
                .append(f(x1)).append(' ').append(f(y1)).append(" m ")
                .append(f(x2)).append(' ').append(f(y2)).append(" l S\n");
    }

    /**
     * Filled pie wedge. Angles are in degrees measured counter-clockwise from the +x axis
     * (90 = 12 o'clock). The wedge runs CLOCKWISE from startDeg for sweepDeg degrees and is
     * outlined with the current stroke colour.
     */
    public void wedge(float cx, float cy, float r, double startDeg, double sweepDeg) {
        if (sweepDeg <= 0) {
            return;
        }
        double a0 = Math.toRadians(startDeg);
        int segs = (int) Math.ceil(sweepDeg / 90.0);
        double step = -Math.toRadians(sweepDeg) / segs; // negative = clockwise
        cur.append("1.5 w ");
        if (sweepDeg >= 359.99) {
            // a full circle: no radius line from the centre (it would show as a stray line)
            cur.append(f(cx + r * Math.cos(a0))).append(' ').append(f(cy + r * Math.sin(a0))).append(" m\n");
        } else {
            cur.append(f(cx)).append(' ').append(f(cy)).append(" m ");
            cur.append(f(cx + r * Math.cos(a0))).append(' ').append(f(cy + r * Math.sin(a0))).append(" l\n");
        }
        for (int i = 0; i < segs; i++) {
            double a = a0 + step * i;
            double b = a + step;
            double k = 4.0 / 3.0 * Math.tan((b - a) / 4.0);
            double x0 = cx + r * Math.cos(a), y0 = cy + r * Math.sin(a);
            double x3 = cx + r * Math.cos(b), y3 = cy + r * Math.sin(b);
            double x1 = x0 + k * r * (-Math.sin(a)), y1 = y0 + k * r * Math.cos(a);
            double x2 = x3 - k * r * (-Math.sin(b)), y2 = y3 - k * r * Math.cos(b);
            cur.append(f(x1)).append(' ').append(f(y1)).append(' ')
                    .append(f(x2)).append(' ').append(f(y2)).append(' ')
                    .append(f(x3)).append(' ').append(f(y3)).append(" c\n");
        }
        cur.append("h B\n");
    }

    // ------------------------------------------------------------------ text

    /** Left-aligned text; (x, y) is the left end of the baseline. Uses the current fill colour. */
    public void text(float x, float y, String s, float size, boolean bold) {
        if (s == null || s.isEmpty()) {
            return;
        }
        cur.append("BT /").append(bold ? "F2" : "F1").append(' ').append(f(size)).append(" Tf ")
                .append(f(x)).append(' ').append(f(y)).append(" Td (")
                .append(encode(s)).append(") Tj ET\n");
    }

    public void textRight(float rightX, float y, String s, float size, boolean bold) {
        text(rightX - width(s, size, bold), y, s, size, bold);
    }

    public void textCentered(float centerX, float y, String s, float size, boolean bold) {
        text(centerX - width(s, size, bold) / 2f, y, s, size, bold);
    }

    public float width(String s, float size, boolean bold) {
        if (s == null) {
            return 0;
        }
        int[] table = bold ? HELV_BOLD : HELV;
        int total = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            total += (c >= 32 && c <= 126) ? table[c - 32] : 556;
        }
        return total * size / 1000f;
    }

    /** Shortens the text with "..." so that it fits into maxWidth. */
    public String fit(String s, float size, boolean bold, float maxWidth) {
        if (s == null) {
            return "";
        }
        if (width(s, size, bold) <= maxWidth) {
            return s;
        }
        String t = s;
        while (t.length() > 1 && width(t + "...", size, bold) > maxWidth) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "...";
    }

    /** Converts text to the bytes of a PDF string literal (kept as chars 0-255) with escaping. */
    private static String encode(String s) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            int b;
            if (c >= 32 && c < 127) {
                b = c;
            } else if (c < 32) {
                b = ' ';
            } else {
                b = String.valueOf(c).getBytes(WIN1252)[0] & 0xFF;
                if (b < 32) {
                    b = ' ';
                }
            }
            if (b == '(' || b == ')' || b == '\\') {
                out.append('\\');
            }
            out.append((char) b);
        }
        return out.toString();
    }

    // ------------------------------------------------------------------ output

    public byte[] toBytes() {
        if (pages.isEmpty()) {
            newPage();
        }
        int n = pages.size();
        // object numbers: 1 catalog, 2 pages, 3 Helvetica, 4 Helvetica-Bold, 5 info,
        // then (page, contents) pairs starting at 6
        int total = 5 + 2 * n;
        long[] offsets = new long[total + 1];
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        write(out, "%PDF-1.4\n%\u00e2\u00e3\u00cf\u00d3\n");

        offsets[1] = out.size();
        write(out, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < n; i++) {
            kids.append(6 + 2 * i).append(" 0 R ");
        }
        offsets[2] = out.size();
        write(out, "2 0 obj\n<< /Type /Pages /Kids [" + kids + "] /Count " + n + " >>\nendobj\n");

        offsets[3] = out.size();
        write(out, "3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>\nendobj\n");
        offsets[4] = out.size();
        write(out, "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>\nendobj\n");

        offsets[5] = out.size();
        write(out, "5 0 obj\n<< /Title (" + encode(title) + ") /Producer (IIAS) >>\nendobj\n");

        for (int i = 0; i < n; i++) {
            int pageObj = 6 + 2 * i;
            int contentObj = pageObj + 1;
            String content = pages.get(i).toString();

            offsets[pageObj] = out.size();
            write(out, pageObj + " 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 "
                    + f(sizes.get(i)[0]) + " " + f(sizes.get(i)[1]) + "] /Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> "
                    + "/Contents " + contentObj + " 0 R >>\nendobj\n");

            offsets[contentObj] = out.size();
            write(out, contentObj + " 0 obj\n<< /Length " + content.length() + " >>\nstream\n");
            write(out, content);
            write(out, "\nendstream\nendobj\n");
        }

        long xref = out.size();
        StringBuilder x = new StringBuilder();
        x.append("xref\n0 ").append(total + 1).append("\n");
        x.append("0000000000 65535 f \n");
        for (int i = 1; i <= total; i++) {
            x.append(String.format(Locale.ROOT, "%010d 00000 n \n", offsets[i]));
        }
        x.append("trailer\n<< /Size ").append(total + 1).append(" /Root 1 0 R /Info 5 0 R >>\n");
        x.append("startxref\n").append(xref).append("\n%%EOF\n");
        write(out, x.toString());
        return out.toByteArray();
    }

    private static void write(ByteArrayOutputStream out, String s) {
        byte[] b = s.getBytes(StandardCharsets.ISO_8859_1);
        out.write(b, 0, b.length);
    }
}
