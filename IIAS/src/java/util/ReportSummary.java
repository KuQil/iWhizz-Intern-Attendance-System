package util;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import model.Attendance;

/**
 * The summary block shared by both PDF exports: totals per status, and the pie chart / percentages
 * of Attended (Present + Out Station + Personal + Medical leave) vs Late vs Absent.
 *
 * The caller decides WHERE each part goes (portrait and landscape pages use different positions),
 * so the numbers and the drawing are identical in every export.
 */
public final class ReportSummary {

    public static final float[] PIE_ATTENDED = {0.18f, 0.55f, 0.25f};
    public static final float[] PIE_LATE = {0.95f, 0.55f, 0.10f};
    public static final float[] PIE_ABSENT = {0.80f, 0.20f, 0.20f};

    private static final float[] DARK = {0.15f, 0.15f, 0.15f};
    private static final float[] GRAY = {0.45f, 0.45f, 0.45f};
    private static final float[] RULE = {0.80f, 0.82f, 0.86f};

    /** days per status, indexed by AttendanceStatus.ordinal() */
    public final int[] count = new int[AttendanceStatus.values().length];
    /** Present + Out Station + Personal + Medical (+ On Leave) */
    public final int attended;
    public final int late;
    public final int absent;
    /** attended + late + absent: the days the pie and its percentages are based on */
    public final int counted;
    /** every recorded day in the period */
    public final int allDays;

    private ReportSummary(Map<LocalDate, Attendance> byDate) {
        for (Attendance a : byDate.values()) {
            count[AttendanceStatus.classify(a.getAttendanceStatus()).ordinal()]++;
        }
        int att = 0;
        for (AttendanceStatus s : AttendanceStatus.values()) {
            if (s.attended) {
                att += count[s.ordinal()];
            }
        }
        attended = att;
        late = count[AttendanceStatus.LATE.ordinal()];
        absent = count[AttendanceStatus.ABSENT.ordinal()];
        counted = attended + late + absent;
        allDays = byDate.size();
    }

    /** @param byDate one row per day, as returned by AttendanceStatus.oneRowPerDay() */
    public static ReportSummary of(Map<LocalDate, Attendance> byDate) {
        return new ReportSummary(byDate);
    }

    public static String pct(int part, int whole) {
        return String.format(Locale.ROOT, "%.1f%%", part * 100.0 / whole);
    }

    /**
     * Table: status, days, % of days, and a total row.
     *
     * @param top   y of the top edge of the table
     * @param rowH  height of one status row (18 is roomy, 15 is compact)
     * @return y of the bottom edge of the table
     */
    public float drawTotalsTable(PdfWriter w, float x, float top, float width, float rowH) {
        w.fillColor(0.93f, 0.95f, 0.98f);
        w.fillRect(x, top - 20, width, 20);
        w.fillColor(DARK[0], DARK[1], DARK[2]);
        w.text(x + 8, top - 14, "Status", 9, true);
        w.textRight(x + width - 70, top - 14, "Days", 9, true);
        w.textRight(x + width - 8, top - 14, "% of days", 9, true);

        float base = rowH - 6; // distance from the row top to the text baseline
        float ry = top - 20;
        for (AttendanceStatus c : AttendanceStatus.values()) {
            int n = count[c.ordinal()];
            if ((c == AttendanceStatus.ON_LEAVE || c == AttendanceStatus.UNKNOWN) && n == 0) {
                continue; // only shown when such rows really exist
            }
            w.fillColor(c.fg[0], c.fg[1], c.fg[2]);
            w.fillRect(x + 8, ry - base, 7, 7);
            w.fillColor(DARK[0], DARK[1], DARK[2]);
            w.text(x + 21, ry - base, c.label, 9, false);
            w.textRight(x + width - 70, ry - base, String.valueOf(n), 9, false);
            w.textRight(x + width - 8, ry - base, allDays == 0 ? "-" : pct(n, allDays), 9, false);
            ry -= rowH;
            w.strokeColor(RULE[0], RULE[1], RULE[2]);
            w.line(x, ry, x + width, ry, 0.5f);
        }
        w.strokeColor(DARK[0], DARK[1], DARK[2]);
        w.line(x, ry, x + width, ry, 1f);
        w.fillColor(DARK[0], DARK[1], DARK[2]);
        w.text(x + 8, ry - (rowH - 5), "Total days recorded", 9, true);
        w.textRight(x + width - 70, ry - (rowH - 5), String.valueOf(allDays), 9, true);
        w.textRight(x + width - 8, ry - (rowH - 5), allDays == 0 ? "-" : "100.0%", 9, true);
        return ry - rowH - 2;
    }

    /** Pie chart (Attended / Late / Absent) with the percentage written inside the larger slices. */
    public void drawPie(PdfWriter w, float cx, float cy, float r) {
        if (counted == 0) {
            w.fillColor(0.92f, 0.92f, 0.92f);
            w.strokeColor(1, 1, 1);
            w.wedge(cx, cy, r, 90, 360);
            w.fillColor(GRAY[0], GRAY[1], GRAY[2]);
            w.textCentered(cx, cy - 3, "No data", 10, true);
            return;
        }
        w.strokeColor(1, 1, 1);
        double start = 90;
        double[] vals = {attended, late, absent};
        float[][] cols = {PIE_ATTENDED, PIE_LATE, PIE_ABSENT};
        for (int i = 0; i < 3; i++) {
            if (vals[i] <= 0) {
                continue;
            }
            double sweep = vals[i] * 360.0 / counted;
            w.fillColor(cols[i][0], cols[i][1], cols[i][2]);
            w.wedge(cx, cy, r, start, sweep);
            // percentage inside the slice, but only when the text fits into the slice
            // (thin slices on a small pie would overlap; the legend always shows every percentage)
            String label = pct((int) vals[i], counted);
            double arcAtLabel = 2 * Math.PI * r * 0.64 * vals[i] / counted;
            if (arcAtLabel >= w.width(label, 9, true)) {
                double mid = Math.toRadians(start - sweep / 2.0);
                float lx = (float) (cx + r * 0.64 * Math.cos(mid));
                float ly = (float) (cy + r * 0.64 * Math.sin(mid));
                w.fillColor(1, 1, 1);
                w.textCentered(lx, ly - 3, label, 9, true);
            }
            start -= sweep;
        }
    }

    /**
     * Legend lines "Attended / Late / Absent - n days (x%)" plus the note explaining Attended.
     *
     * @param x      left edge of the legend
     * @param y      baseline of the first line
     * @param rightX right edge for the "n days (x%)" values
     * @return y of the line below the note
     */
    public float drawLegend(PdfWriter w, float x, float y, float rightX) {
        String[] names = {"Attended", "Late", "Absent"};
        int[] vv = {attended, late, absent};
        float[][] cols = {PIE_ATTENDED, PIE_LATE, PIE_ABSENT};
        float ly = y;
        for (int i = 0; i < 3; i++) {
            w.fillColor(cols[i][0], cols[i][1], cols[i][2]);
            w.fillRect(x, ly - 1, 9, 9);
            w.fillColor(DARK[0], DARK[1], DARK[2]);
            w.text(x + 15, ly, names[i], 9, true);
            String v = vv[i] + (vv[i] == 1 ? " day" : " days") + "  ("
                    + (counted == 0 ? "-" : pct(vv[i], counted)) + ")";
            w.textRight(rightX, ly, v, 9, false);
            ly -= 16;
        }
        w.fillColor(GRAY[0], GRAY[1], GRAY[2]);
        w.text(x, ly - 2, "Attended = Present + Out Station + Personal + Medical leave"
                + (count[AttendanceStatus.ON_LEAVE.ordinal()] > 0 ? " + On Leave" : ""), 7.5f, false);
        return ly - 14;
    }
}
