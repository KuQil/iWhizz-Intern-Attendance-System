package util;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import model.Attendance;

/**
 * Shared by both PDF exports: turns the status texts stored in the database into one fixed
 * set of categories (with a label, a short matrix code and colours), and reduces the rows of
 * a period to one row per day.
 */
public enum AttendanceStatus {

    PRESENT("Present", "P", true, new float[]{0.18f, 0.49f, 0.20f}, new float[]{0.91f, 0.96f, 0.91f}),
    LATE("Late", "L", false, new float[]{0.80f, 0.40f, 0.00f}, new float[]{1.00f, 0.95f, 0.87f}),
    OUT_STATION("Out Station", "OS", true, new float[]{0.08f, 0.40f, 0.75f}, new float[]{0.89f, 0.95f, 0.99f}),
    PERSONAL("Personal Leave", "PL", true, new float[]{0.42f, 0.20f, 0.62f}, new float[]{0.95f, 0.91f, 0.98f}),
    MEDICAL("Medical Leave", "ML", true, new float[]{0.00f, 0.47f, 0.52f}, new float[]{0.88f, 0.96f, 0.96f}),
    ON_LEAVE("On Leave", "OL", true, new float[]{0.35f, 0.35f, 0.45f}, new float[]{0.92f, 0.92f, 0.95f}),
    ABSENT("Absent", "A", false, new float[]{0.78f, 0.16f, 0.16f}, new float[]{1.00f, 0.92f, 0.93f}),
    UNKNOWN("Other", "?", false, new float[]{0.40f, 0.40f, 0.40f}, new float[]{0.93f, 0.93f, 0.93f});

    public final String label;
    public final String code;
    /** true = counts as "attending" (present, out station and all kinds of approved leave). */
    public final boolean attended;
    public final float[] fg;
    public final float[] bg;

    AttendanceStatus(String label, String code, boolean attended, float[] fg, float[] bg) {
        this.label = label;
        this.code = code;
        this.attended = attended;
        this.fg = fg;
        this.bg = bg;
    }

    /** Understands every spelling the system has ever stored (old and new). */
    public static AttendanceStatus classify(String status) {
        if (status == null) {
            return UNKNOWN;
        }
        switch (status.trim().toLowerCase(Locale.ROOT)) {
            case "present":
                return PRESENT;
            case "late":
                return LATE;
            case "out station":
            case "outstation":
                return OUT_STATION;
            case "personal":
            case "personal leave":
                return PERSONAL;
            case "medical":
            case "medical leave":
                return MEDICAL;
            case "on leave":
                return ON_LEAVE;
            case "absent":
                return ABSENT;
            default:
                return UNKNOWN;
        }
    }

    private static int score(Attendance a) {
        return (a.getClockIn() != null ? 4 : 0) + (classify(a.getAttendanceStatus()) != ABSENT ? 2 : 0);
    }

    /**
     * One row per day inside [from, to]. If a day still has several rows (old duplicates), the most
     * meaningful one wins: a row with a clock-in, then a non-Absent row, then the newest row.
     */
    public static Map<LocalDate, Attendance> oneRowPerDay(List<Attendance> rows, LocalDate from, LocalDate to) {
        Map<LocalDate, Attendance> byDate = new TreeMap<>();
        if (rows == null) {
            return byDate;
        }
        for (Attendance a : rows) {
            if (a.getAttendanceDate() == null) {
                continue;
            }
            LocalDate d = a.getAttendanceDate().toLocalDate();
            if (d.isBefore(from) || d.isAfter(to)) {
                continue;
            }
            Attendance old = byDate.get(d);
            if (old == null || score(a) > score(old)
                    || (score(a) == score(old) && a.getAttendanceId() > old.getAttendanceId())) {
                byDate.put(d, a);
            }
        }
        return byDate;
    }
}
