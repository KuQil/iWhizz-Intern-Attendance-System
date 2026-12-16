package util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import model.Attendance;
import model.User;

/**
 * Builds the per-intern attendance report as a PDF:
 *  - intern full name, report period, internship period
 *  - total number of days per status
 *  - pie chart / percentages: Attended (Present + Out Station + Personal + Medical leave) vs Late vs Absent
 *  - table of the daily attendance status
 */
public class InternReportPdf {

    private static final float[] NAVY = {0.10f, 0.24f, 0.45f};
    private static final float[] GRAY = {0.45f, 0.45f, 0.45f};
    private static final float[] DARK = {0.15f, 0.15f, 0.15f};
    private static final float[] RULE = {0.80f, 0.82f, 0.86f};

    private static final float M = 40f;
    private static final float W = PdfWriter.PAGE_W;
    private static final float H = PdfWriter.PAGE_H;
    private static final float ROW_H = 17f;
    private static final float BOTTOM = 55f;

    public static byte[] build(User intern, LocalDate from, LocalDate to,
            List<Attendance> rows, LocalDateTime generatedAt) {

        // ---- one row per day (if old duplicate rows exist, keep the most meaningful one)
        Map<LocalDate, Attendance> byDate = AttendanceStatus.oneRowPerDay(rows, from, to);

        ReportSummary sum = ReportSummary.of(byDate);

        String name = intern.getFullName() == null ? "-" : intern.getFullName();

        PdfWriter w = new PdfWriter();
        w.setTitle("Attendance Report - " + name);
        w.newPage();

        // ================================================================ banner
        w.fillColor(NAVY[0], NAVY[1], NAVY[2]);
        w.fillRect(0, H - 64, W, 64);
        w.fillColor(1, 1, 1);
        w.text(M, H - 32, "Intern Attendance Report", 20, true);
        w.fillColor(0.80f, 0.87f, 0.95f);
        w.text(M, H - 50, "iWhizz Intern Attendance System", 10, false);
        w.textRight(W - M, H - 30, "Generated", 8, false);
        w.textRight(W - M, H - 43, generatedAt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")), 9, true);

        // ================================================================ intern details
        float y = H - 64 - 28;
        // The full name gets its own full-width line and only shrinks (down to 7 pt) if it is
        // extremely long, so it is never cut off.
        label(w, "FULL NAME", M, y);
        float nameSize = 18;
        while (nameSize > 7 && w.width(name, nameSize, true) > W - 2 * M) {
            nameSize -= 0.5f;
        }
        w.fillColor(DARK[0], DARK[1], DARK[2]);
        w.text(M, y - 20, name, nameSize, true);

        y -= 50;
        label(w, "USERNAME", M, y);
        valueSmall(w, w.fit(intern.getUsername() == null ? "-" : intern.getUsername(), 11, true, 145), M, y - 15);
        label(w, "REPORT PERIOD", 200, y);
        valueSmall(w, from + "  to  " + to, 200, y - 15);
        label(w, "INTERNSHIP PERIOD", 385, y);
        String period = (intern.getInternshipStart() != null ? intern.getInternshipStart().toString() : "-")
                + "  to  " + (intern.getInternshipEnd() != null ? intern.getInternshipEnd().toString() : "-");
        valueSmall(w, period, 385, y - 15);

        y -= 44;

        // ================================================================ summary
        sectionTitle(w, "Attendance Summary", y);
        y -= 24;
        float top = y;

        // ---- totals table (left), pie chart (right) and its legend underneath
        sum.drawTotalsTable(w, M, top, 235, 18);
        float cx = 435, r = 62, cy = top - 6 - r;
        sum.drawPie(w, cx, cy, r);
        sum.drawLegend(w, 330, cy - r - 20, W - M);

        y = top - 215;

        drawDailyList(w, y, name, byDate);

        // ================================================================ footers
        int pages = w.pageCount();
        for (int p = 0; p < pages; p++) {
            w.gotoPage(p);
            w.strokeColor(RULE[0], RULE[1], RULE[2]);
            w.line(M, 40, W - M, 40, 0.5f);
            w.fillColor(GRAY[0], GRAY[1], GRAY[2]);
            w.text(M, 27, "IIAS Attendance Report - " + w.fit(name, 8, false, 360), 8, false);
            w.textRight(W - M, 27, "Page " + (p + 1) + " of " + pages, 8, false);
        }
        return w.toBytes();
    }

    // ------------------------------------------------------------------ daily list

    private static void drawDailyList(PdfWriter w, float y, String name, Map<LocalDate, Attendance> byDate) {
        float[] colX = {M, 130, 220, 350, 450};
        float[] colW = {90, 90, 130, 100, 105};
        String[] heads = {"Date", "Day", "Status", "Clock In", "Clock Out"};

        if (y < BOTTOM + 20 + ROW_H * 3 + 30) {
            w.newPage();
            y = H - 50;
        }
        sectionTitle(w, "Daily Attendance", y);
        y -= 12;
        y = tableHeader(w, colX, heads, y);

        if (byDate.isEmpty()) {
            w.fillColor(GRAY[0], GRAY[1], GRAY[2]);
            w.text(M + 4, y - 14, "No attendance records found for this period.", 9, false);
        }

        DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("HH:mm");
        int i = 0;
        for (Map.Entry<LocalDate, Attendance> e : byDate.entrySet()) {
            if (y - ROW_H < BOTTOM) {
                w.newPage();
                y = H - 50;
                w.fillColor(NAVY[0], NAVY[1], NAVY[2]);
                w.text(M, y, "Daily Attendance (continued)", 11, true);
                w.fillColor(GRAY[0], GRAY[1], GRAY[2]);
                w.textRight(W - M, y, w.fit(name, 10, true, 320), 10, true);
                w.fillColor(NAVY[0], NAVY[1], NAVY[2]);
                y -= 10;
                y = tableHeader(w, colX, heads, y);
            }
            Attendance a = e.getValue();
            AttendanceStatus c = AttendanceStatus.classify(a.getAttendanceStatus());
            if (i % 2 == 1) {
                w.fillColor(0.97f, 0.97f, 0.98f);
                w.fillRect(M, y - ROW_H, W - 2 * M, ROW_H);
            }
            float base = y - 12;
            w.fillColor(DARK[0], DARK[1], DARK[2]);
            w.text(colX[0] + 4, base, e.getKey().toString(), 9, false);
            w.text(colX[1] + 4, base, e.getKey().getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH), 9, false);

            w.fillColor(c.bg[0], c.bg[1], c.bg[2]);
            w.fillRect(colX[2] + 2, y - ROW_H + 2, colW[2] - 6, ROW_H - 4);
            w.fillColor(c.fg[0], c.fg[1], c.fg[2]);
            String shown = c == AttendanceStatus.UNKNOWN
                    ? (a.getAttendanceStatus() == null || a.getAttendanceStatus().trim().isEmpty() ? "-" : a.getAttendanceStatus().trim())
                    : c.label;
            w.text(colX[2] + 8, base, w.fit(shown, 8.5f, true, colW[2] - 16), 8.5f, true);

            w.fillColor(DARK[0], DARK[1], DARK[2]);
            w.text(colX[3] + 4, base, a.getClockIn() == null ? "-" : a.getClockIn().toLocalDateTime().format(timeFmt), 9, false);
            w.text(colX[4] + 4, base, a.getClockOut() == null ? "-" : a.getClockOut().toLocalDateTime().format(timeFmt), 9, false);
            y -= ROW_H;
            i++;
        }
    }

    // ------------------------------------------------------------------ helpers

    private static void label(PdfWriter w, String text, float x, float y) {
        w.fillColor(GRAY[0], GRAY[1], GRAY[2]);
        w.text(x, y, text, 7.5f, true);
    }

    private static void valueSmall(PdfWriter w, String text, float x, float y) {
        w.fillColor(DARK[0], DARK[1], DARK[2]);
        w.text(x, y, text, 11, true);
    }

    private static void sectionTitle(PdfWriter w, String text, float y) {
        w.fillColor(NAVY[0], NAVY[1], NAVY[2]);
        w.text(M, y, text, 13, true);
        w.strokeColor(RULE[0], RULE[1], RULE[2]);
        w.line(M, y - 6, W - M, y - 6, 1f);
    }

    /** Draws the dark header row of the daily table; returns the y just below it. */
    private static float tableHeader(PdfWriter w, float[] colX, String[] heads, float y) {
        w.fillColor(NAVY[0], NAVY[1], NAVY[2]);
        w.fillRect(M, y - 20, W - 2 * M, 20);
        w.fillColor(1, 1, 1);
        for (int i = 0; i < heads.length; i++) {
            w.text(colX[i] + 4, y - 14, heads[i], 9, true);
        }
        return y - 20;
    }
}
