package util;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import model.Attendance;
import model.User;

/**
 * Attendance matrix as a landscape PDF: one row per month, one column per day of the month,
 * so the whole internship fits in a single table. Each cell shows a short status code
 * (P, L, OS, PL, ML, A ...) - the same idea as the "Graphic Matrix" page, but for every month at once.
 */
public class InternMatrixPdf {

    private static final float[] NAVY = {0.10f, 0.24f, 0.45f};
    private static final float[] GRAY = {0.45f, 0.45f, 0.45f};
    private static final float[] DARK = {0.15f, 0.15f, 0.15f};
    private static final float[] RULE = {0.80f, 0.82f, 0.86f};
    private static final float[] OFF_DAY = {0.86f, 0.87f, 0.90f};

    // landscape A4
    private static final float W = PdfWriter.PAGE_H;
    private static final float H = PdfWriter.PAGE_W;
    private static final float M = 28f;
    private static final float MONTH_COL = 74f;
    private static final float ROW_H = 23f;
    private static final float HEAD_H = 20f;
    private static final float BOTTOM = 52f;

    public static byte[] build(User intern, LocalDate from, LocalDate to,
            List<Attendance> rows, LocalDateTime generatedAt) {

        Map<LocalDate, Attendance> byDate = AttendanceStatus.oneRowPerDay(rows, from, to);
        String name = intern.getFullName() == null ? "-" : intern.getFullName();

        float dayW = (W - 2 * M - MONTH_COL) / 31f;

        PdfWriter w = new PdfWriter();
        w.setTitle("Attendance Matrix - " + name);
        w.newPage(W, H);

        // ================================================================ banner
        w.fillColor(NAVY[0], NAVY[1], NAVY[2]);
        w.fillRect(0, H - 46, W, 46);
        w.fillColor(1, 1, 1);
        w.text(M, H - 29, "Attendance Matrix", 18, true);
        w.fillColor(0.80f, 0.87f, 0.95f);
        w.text(M + w.width("Attendance Matrix", 18, true) + 14, H - 29, "iWhizz Intern Attendance System", 9, false);
        w.textRight(W - M, H - 22, "Generated", 8, false);
        w.textRight(W - M, H - 35, generatedAt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")), 9, true);

        // ================================================================ intern details
        float y = H - 46 - 22;
        label(w, "FULL NAME", M, y);
        float nameSize = 16;
        while (nameSize > 7 && w.width(name, nameSize, true) > W - 2 * M) {
            nameSize -= 0.5f;
        }
        w.fillColor(DARK[0], DARK[1], DARK[2]);
        w.text(M, y - 18, name, nameSize, true);

        y -= 44;
        label(w, "USERNAME", M, y);
        value(w, w.fit(intern.getUsername() == null ? "-" : intern.getUsername(), 11, true, 200), M, y - 15);
        label(w, "REPORT PERIOD", 290, y);
        value(w, from + "  to  " + to, 290, y - 15);
        label(w, "INTERNSHIP PERIOD", 540, y);
        String period = (intern.getInternshipStart() != null ? intern.getInternshipStart().toString() : "-")
                + "  to  " + (intern.getInternshipEnd() != null ? intern.getInternshipEnd().toString() : "-");
        value(w, period, 540, y - 15);

        y -= 32;

        // ================================================================ summary (same numbers and pie as the report PDF)
        ReportSummary sum = ReportSummary.of(byDate);
        y -= 10;
        sectionTitle(w, "Attendance Summary", y);
        y -= 22;
        float top = y;
        float tableBottom = sum.drawTotalsTable(w, M, top, 235, 15);
        float pieR = 46;
        float pieX = M + 235 + 36 + pieR;
        float pieY = top - 4 - pieR;
        sum.drawPie(w, pieX, pieY, pieR);
        float legendX = pieX + pieR + 34;
        sum.drawLegend(w, legendX, top - 30, legendX + 250);
        y = Math.min(tableBottom, pieY - pieR) - 24;

        // ================================================================ matrix
        if (y < BOTTOM + 14 + HEAD_H + ROW_H * 2) { // not even room for the header and two rows
            w.newPage(W, H);
            y = H - 40;
        }
        sectionTitle(w, "Monthly Attendance Table", y);
        y -= 12;
        y = tableHeader(w, dayW, y);

        boolean usedOnLeave = false;
        boolean usedUnknown = false;

        List<YearMonth> months = new ArrayList<>();
        for (YearMonth ym = YearMonth.from(from); !ym.isAfter(YearMonth.from(to)); ym = ym.plusMonths(1)) {
            months.add(ym);
        }

        for (YearMonth ym : months) {
            if (y - ROW_H < BOTTOM) {
                w.newPage(W, H);
                y = H - 40;
                w.fillColor(NAVY[0], NAVY[1], NAVY[2]);
                w.text(M, y, "Attendance Matrix (continued)", 12, true);
                w.fillColor(GRAY[0], GRAY[1], GRAY[2]);
                w.textRight(W - M, y, w.fit(name, 10, true, 400), 10, true);
                y -= 10;
                y = tableHeader(w, dayW, y);
            }

            // month label
            w.fillColor(0.93f, 0.95f, 0.98f);
            w.fillRect(M, y - ROW_H + 0.5f, MONTH_COL - 1, ROW_H - 1);
            w.fillColor(DARK[0], DARK[1], DARK[2]);
            w.text(M + 6, y - 15, ym.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + ym.getYear(), 9, true);

            for (int d = 1; d <= ym.lengthOfMonth(); d++) {
                LocalDate date = ym.atDay(d);
                float x = M + MONTH_COL + (d - 1) * dayW;
                if (date.isBefore(from) || date.isAfter(to)) {
                    continue; // outside the report period: left empty
                }
                Attendance a = byDate.get(date);
                if (a != null) {
                    AttendanceStatus s = AttendanceStatus.classify(a.getAttendanceStatus());
                    usedOnLeave |= s == AttendanceStatus.ON_LEAVE;
                    usedUnknown |= s == AttendanceStatus.UNKNOWN;
                    cell(w, x, y, dayW, s.bg, s.fg, s.code);
                } else if (date.getDayOfWeek() == DayOfWeek.FRIDAY) {
                    cell(w, x, y, dayW, OFF_DAY, GRAY, "");
                } else {
                    cell(w, x, y, dayW, new float[]{0.98f, 0.98f, 0.98f}, GRAY, "-");
                }
            }
            // row separator
            w.strokeColor(RULE[0], RULE[1], RULE[2]);
            w.line(M, y - ROW_H, W - M, y - ROW_H, 0.4f);
            y -= ROW_H;
        }

        // ================================================================ legend
        y -= 22;
        if (y < BOTTOM + 14) {
            w.newPage(W, H);
            y = H - 50;
        }
        w.fillColor(DARK[0], DARK[1], DARK[2]);
        w.text(M, y + 2, "Legend:", 8.5f, true);
        float lx = M + 46;
        List<Object[]> entries = new ArrayList<>(); // {bg, fg, code, label}
        for (AttendanceStatus s : AttendanceStatus.values()) {
            if ((s == AttendanceStatus.ON_LEAVE && !usedOnLeave) || (s == AttendanceStatus.UNKNOWN && !usedUnknown)) {
                continue;
            }
            entries.add(new Object[]{s.bg, s.fg, s.code, s.label});
        }
        entries.add(new Object[]{OFF_DAY, GRAY, "", "Friday (off day)"});
        entries.add(new Object[]{new float[]{0.98f, 0.98f, 0.98f}, GRAY, "-", "No record"});
        for (Object[] e : entries) {
            String text = (String) e[3];
            if (lx + 27 + w.width(text, 8.5f, false) > W - M) { // wrap onto a second line
                lx = M + 46;
                y -= 20;
            }
            lx = legendItem(w, lx, y, (float[]) e[0], (float[]) e[1], (String) e[2], text);
        }

        // ================================================================ footers
        int pages = w.pageCount();
        for (int p = 0; p < pages; p++) {
            w.gotoPage(p);
            w.strokeColor(RULE[0], RULE[1], RULE[2]);
            w.line(M, 36, W - M, 36, 0.5f);
            w.fillColor(GRAY[0], GRAY[1], GRAY[2]);
            w.text(M, 23, "IIAS Attendance Matrix - " + w.fit(name, 8, false, 460), 8, false);
            w.textRight(W - M, 23, "Page " + (p + 1) + " of " + pages, 8, false);
        }
        return w.toBytes();
    }

    // ------------------------------------------------------------------ helpers

    /** Draws the dark header row (Month, 1 ... 31); returns the y just below it. */
    private static float tableHeader(PdfWriter w, float dayW, float y) {
        w.fillColor(NAVY[0], NAVY[1], NAVY[2]);
        w.fillRect(M, y - HEAD_H, W - 2 * M, HEAD_H);
        w.fillColor(1, 1, 1);
        w.text(M + 6, y - 14, "Month", 9, true);
        for (int d = 1; d <= 31; d++) {
            w.textCentered(M + MONTH_COL + (d - 1) * dayW + dayW / 2f, y - 14, String.valueOf(d), 8, true);
        }
        return y - HEAD_H;
    }

    private static void cell(PdfWriter w, float x, float yTop, float dayW, float[] bg, float[] fg, String text) {
        w.fillColor(bg[0], bg[1], bg[2]);
        w.fillRect(x + 0.5f, yTop - ROW_H + 0.5f, dayW - 1, ROW_H - 1);
        if (!text.isEmpty()) {
            w.fillColor(fg[0], fg[1], fg[2]);
            w.textCentered(x + dayW / 2f, yTop - 14.5f, text, text.length() > 1 ? 7.5f : 8.5f, true);
        }
    }

    /** One legend entry (coloured chip + text); returns the x where the next entry starts. */
    private static float legendItem(PdfWriter w, float x, float y, float[] bg, float[] fg, String code, String text) {
        w.fillColor(bg[0], bg[1], bg[2]);
        w.fillRect(x, y - 2, 22, 13);
        if (!code.isEmpty()) {
            w.fillColor(fg[0], fg[1], fg[2]);
            w.textCentered(x + 11, y + 1.5f, code, 7.5f, true);
        }
        w.fillColor(DARK[0], DARK[1], DARK[2]);
        w.text(x + 27, y + 1, text, 8.5f, false);
        return x + 27 + w.width(text, 8.5f, false) + 16;
    }

    private static void sectionTitle(PdfWriter w, String text, float y) {
        w.fillColor(NAVY[0], NAVY[1], NAVY[2]);
        w.text(M, y, text, 13, true);
        w.strokeColor(RULE[0], RULE[1], RULE[2]);
        w.line(M, y - 6, W - M, y - 6, 1f);
    }

    private static void label(PdfWriter w, String text, float x, float y) {
        w.fillColor(GRAY[0], GRAY[1], GRAY[2]);
        w.text(x, y, text, 7.5f, true);
    }

    private static void value(PdfWriter w, String text, float x, float y) {
        w.fillColor(DARK[0], DARK[1], DARK[2]);
        w.text(x, y, text, 11, true);
    }
}
