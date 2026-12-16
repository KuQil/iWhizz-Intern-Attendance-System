package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import model.Attendance;
import util.DatabaseConnection;

/**
 * Stateless DAO: every method opens its own connection and closes it again.
 *
 * The old version opened ONE connection in the constructor and never closed it.
 * Every page that did "new AttendanceDAO()" leaked a connection (the database
 * eventually refuses new ones), and the servlets that created the DAO once in
 * init() kept using a connection that the server drops after it has been idle.
 */
public class AttendanceDAO {

    public AttendanceDAO() {
        // nothing to hold on to
    }

    private Attendance mapRow(ResultSet rs, boolean withUserName) throws SQLException {
        Attendance attendance = new Attendance();
        attendance.setAttendanceId(rs.getInt("attendance_id"));
        attendance.setUserId(rs.getInt("user_id"));
        if (withUserName) {
            attendance.setUserName(rs.getString("name"));
        }
        attendance.setAttendanceDate(rs.getDate("attendance_date"));
        attendance.setClockIn(rs.getTimestamp("clock_in"));
        attendance.setClockOut(rs.getTimestamp("clock_out"));
        attendance.setAttendanceStatus(rs.getString("attendance_status"));
        attendance.setSelfiePathIn(rs.getString("selfie_path_in"));
        attendance.setSelfiePathOut(rs.getString("selfie_path_out"));
        attendance.setComment(rs.getString("comm"));
        return attendance;
    }

    // CHECK IF USER HAS AN ATTENDANCE RECORD TODAY
    public Attendance getTodayAttendance(int userId) {
        // If a user ever has two rows for the same day, prefer the one that has a clock-in,
        // then the newest one, so the result is always the same.
        String sql = "SELECT * FROM attendance "
                + "WHERE user_id = ? AND attendance_date = CURDATE() "
                + "ORDER BY (clock_in IS NOT NULL) DESC, attendance_id DESC LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs, false);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    // CLOCK IN
    public boolean clockIn(int userId, String status, String selfiePathIn, String commentIn) {
        // Only a row that has not been clocked in yet can be clocked in, so a double submit
        // can no longer overwrite the first clock-in time. (Which days are clockable is still
        // decided by the rows your database seeds and by attendance.jsp.)
        String sql = "UPDATE attendance "
                + "SET clock_in = NOW(), "
                + "    attendance_status = ?, "
                + "    selfie_path_in = ?, "
                + "    comm = ? "
                + "WHERE user_id = ? "
                + "  AND attendance_date = CURDATE() "
                + "  AND clock_in IS NULL";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, selfiePathIn);
            ps.setString(3, commentIn);
            ps.setInt(4, userId);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    // CLOCK OUT (the row must belong to the logged-in intern)
    public boolean clockOut(String selfiePathOut, int attID, int userId) {
        String sql = "UPDATE attendance "
                + "SET clock_out = NOW(), selfie_path_out = ? "
                + "WHERE attendance_id = ? "
                + "AND user_id = ? "
                + "AND clock_out IS NULL "
                + "AND clock_in IS NOT NULL";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, selfiePathOut);
            ps.setInt(2, attID);
            ps.setInt(3, userId);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    // GET ATTENDANCE HISTORY
    public List<Attendance> getAttendanceHistory(int userId) {
        List<Attendance> list = new ArrayList<>();
        String sql = "SELECT * FROM attendance "
                + "WHERE user_id = ? "
                + "AND attendance_date <= DATE_ADD(CURDATE(), INTERVAL 1 DAY) "
                + "ORDER BY attendance_date DESC, attendance_id DESC";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs, false));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    // SUPERVISOR VIEW ALL ATTENDANCE
    public List<Attendance> getAllSystemAttendance() {
        List<Attendance> attendanceList = new ArrayList<>();
        String sql = "SELECT a.*, u.full_name AS name FROM attendance a "
                + "INNER JOIN users u ON a.user_id = u.user_id "
                + "WHERE a.attendance_date <= DATE_ADD(CURDATE(), INTERVAL 1 DAY) "
                + "ORDER BY a.attendance_date DESC, a.clock_in DESC";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                attendanceList.add(mapRow(rs, true));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return attendanceList;
    }

    // SUPERVISOR DASHBOARD: everyone's record for today
    public List<Attendance> getTodayAttendance() {
        List<Attendance> attendanceList = new ArrayList<>();
        String sql = "SELECT a.*, u.full_name AS name FROM attendance a "
                + "INNER JOIN users u ON a.user_id = u.user_id "
                + "WHERE a.attendance_date = CURDATE() "
                + "ORDER BY a.clock_in DESC";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                attendanceList.add(mapRow(rs, true));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return attendanceList;
    }

    // Most recent PAST day where the intern clocked in but never clocked out (null if none)
    public Attendance clockOutCheck(int userId) {
        // "clock_in IS NOT NULL" is inside the sub-query on purpose: approved-leave rows
        // (Personal / Medical / Out Station) have no clock-in and must not hide an older
        // session that was left open.
        String sql = "SELECT * FROM ("
                + "    SELECT * FROM attendance "
                + "    WHERE user_id = ? "
                + "      AND attendance_date < CURDATE() "
                + "      AND clock_in IS NOT NULL "
                + "    ORDER BY attendance_date DESC, clock_in DESC "
                + "    LIMIT 1"
                + ") AS latest_session "
                + "WHERE latest_session.clock_out IS NULL";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Attendance attendance = new Attendance();
                    attendance.setAttendanceId(rs.getInt("attendance_id"));
                    attendance.setClockIn(rs.getTimestamp("clock_in"));
                    attendance.setClockOut(rs.getTimestamp("clock_out"));
                    return attendance;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    // SUPERVISOR REPORT
    // Leave days are stored by LeaveDAO.approveLeave() as the leave type ("Personal", "Medical",
    // "Out Station"), and on-field clock-ins as "Out Station" (the nightly event relies on that
    // exact text). The old report looked for "Medical Leave", "Personal Leave" and "Outstation",
    // so those days were never counted. Both spellings are accepted so older rows still count.
    public List<Map<String, Object>> getAttendanceSummary(String startDate, String endDate) {
        List<Map<String, Object>> summaryList = new ArrayList<>();
        boolean hasRange = startDate != null && !startDate.isEmpty()
                && endDate != null && !endDate.isEmpty();
        // The date range belongs in the JOIN, not the WHERE: in the WHERE it silently drops
        // every intern who has no record in the range instead of showing zeros.
        String sql = "SELECT u.user_id, u.full_name, u.username, "
                + "SUM(CASE WHEN a.attendance_status IN ('Present', 'Out Station', 'Outstation') THEN 1 ELSE 0 END) AS attended_days, "
                + "SUM(CASE WHEN a.attendance_status = 'Late' THEN 1 ELSE 0 END) AS late_days, "
                + "SUM(CASE WHEN a.attendance_status = 'Absent' THEN 1 ELSE 0 END) AS absent_days, "
                + "SUM(CASE WHEN a.attendance_status IN ('Medical', 'Medical Leave') THEN 1 ELSE 0 END) AS medical_leave, "
                + "SUM(CASE WHEN a.attendance_status IN ('Personal', 'Personal Leave') THEN 1 ELSE 0 END) AS personal_leave "
                + "FROM users u "
                + "LEFT JOIN attendance a ON u.user_id = a.user_id "
                + (hasRange ? "AND a.attendance_date BETWEEN ? AND ? " : "")
                + "WHERE u.role = 'intern' AND u.account_status = 'active' "
                + "GROUP BY u.user_id, u.full_name, u.username ORDER BY u.full_name ASC";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            if (hasRange) {
                ps.setString(1, startDate);
                ps.setString(2, endDate);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("userId", rs.getInt("user_id"));
                    row.put("fullName", rs.getString("full_name"));
                    row.put("username", rs.getString("username"));
                    row.put("attendedDays", rs.getInt("attended_days"));
                    row.put("lateDays", rs.getInt("late_days"));
                    row.put("absentDays", rs.getInt("absent_days"));
                    row.put("medicalLeave", rs.getInt("medical_leave"));
                    row.put("personalLeave", rs.getInt("personal_leave"));
                    summaryList.add(row);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return summaryList;
    }

    // MONTHLY MATRIX: day of month -> status
    public Map<Integer, String> getMonthlyAttendanceMap(int userId, int year, int month) {
        Map<Integer, String> map = new HashMap<>();
        String sql = "SELECT DAY(attendance_date) AS day_num, attendance_status FROM attendance "
                + "WHERE user_id = ? AND YEAR(attendance_date) = ? AND MONTH(attendance_date) = ? "
                + "ORDER BY attendance_id ASC";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, year);
            ps.setInt(3, month);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getInt("day_num"), rs.getString("attendance_status"));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return map;
    }

    // ALL ROWS OF ONE INTERN BETWEEN TWO DATES (used by the PDF report), oldest first
    public List<Attendance> getAttendanceRange(int userId, java.sql.Date from, java.sql.Date to) {
        List<Attendance> list = new ArrayList<>();
        String sql = "SELECT * FROM attendance "
                + "WHERE user_id = ? AND attendance_date BETWEEN ? AND ? "
                + "ORDER BY attendance_date ASC, attendance_id ASC";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setDate(2, from);
            ps.setDate(3, to);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs, false));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    // SAVE COMMENTS the intern edited on the "My Records" page (only their own rows)
    public boolean updateComments(int userId, Map<Integer, String> comments) {
        if (comments == null || comments.isEmpty()) {
            return true;
        }
        String sql = "UPDATE attendance SET comm = ? WHERE attendance_id = ? AND user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Map.Entry<Integer, String> entry : comments.entrySet()) {
                ps.setString(1, entry.getValue());
                ps.setInt(2, entry.getKey());
                ps.setInt(3, userId);
                ps.addBatch();
            }
            ps.executeBatch();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }
}
