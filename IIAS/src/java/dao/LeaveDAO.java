package dao;

import model.LeaveApplication;
import util.DatabaseConnection;

import java.sql.*;
import java.time.LocalDate;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;

public class LeaveDAO {

    /*
     * Apply Leave
     */
    public boolean applyLeave(LeaveApplication leave) {

        String sql
                = "INSERT INTO leave_application "
                + "(user_id, leave_type, start_date, end_date, "
                + "total_days, reason, docs) "
                + "VALUES (?,?,?,?,?,?,?)";

        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, leave.getUserId());
            ps.setString(2, leave.getLeaveType());
            ps.setDate(3, leave.getStartDate());
            ps.setDate(4, leave.getEndDate());
            ps.setInt(5, leave.getTotalDays());
            ps.setString(6, leave.getReason());
            ps.setString(7, leave.getDocs());

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            e.printStackTrace();
        }

        return false;
    }

    /*
     * Intern Leave History
     */
    public List<LeaveApplication> getLeaveHistory(int userId) {

        List<LeaveApplication> list
                = new ArrayList<>();

        String sql
                = "SELECT * FROM leave_application "
                + "WHERE user_id=? "
                + "ORDER BY applied_date DESC";

        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {

                LeaveApplication leave = new LeaveApplication();
                leave.setLeaveId(rs.getInt("leave_id"));
                leave.setUserId(rs.getInt("user_id"));
                leave.setLeaveType(rs.getString("leave_type"));
                leave.setStartDate(rs.getDate("start_date"));
                leave.setEndDate(rs.getDate("end_date"));
                leave.setTotalDays(rs.getInt("total_days"));
                leave.setReason(rs.getString("reason"));
                leave.setDocs(rs.getString("docs"));
                leave.setStatus(rs.getString("status"));
                leave.setAppliedDate(rs.getTimestamp("applied_date"));
                leave.setReviewedDate(rs.getTimestamp("reviewed_date"));
                list.add(leave);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    /*
     * Supervisor Pending Leave List
     */
    public List<LeaveApplication> getPendingLeaves() {

        List<LeaveApplication> list = new ArrayList<>();

        String sql
                = "SELECT l.*, u.full_name "
                + "FROM leave_application l "
                + "JOIN users u "
                + "ON l.user_id=u.user_id "
                + "WHERE l.status='Pending' "
                + "ORDER BY l.applied_date ASC";

        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {

                LeaveApplication leave = new LeaveApplication();
                leave.setLeaveId(rs.getInt("leave_id"));
                leave.setUserId(rs.getInt("user_id"));
                leave.setInternName(rs.getString("full_name"));
                leave.setLeaveType(rs.getString("leave_type"));
                leave.setStartDate(rs.getDate("start_date"));
                leave.setEndDate(rs.getDate("end_date"));
                leave.setTotalDays(rs.getInt("total_days"));
                leave.setReason(rs.getString("reason"));
                leave.setDocs(rs.getString("docs"));
                leave.setStatus(rs.getString("status"));
                leave.setAppliedDate(rs.getTimestamp("applied_date"));
                list.add(leave);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    //Remaining Personal Leave
    public int getRemainingPersonalLeave(int userId) {
        int totalEntitlement = 0;
        int daysUsed = 0;

        String sql = "SELECT "
                + "  (SELECT personal_leave_remaining FROM users WHERE user_id = ?) AS entitlement, "
                + "  (SELECT COUNT(*) FROM attendance WHERE user_id = ? AND attendance_status = 'Personal') AS used";

        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setInt(2, userId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalEntitlement = rs.getInt("entitlement");
                    daysUsed = rs.getInt("used");
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return totalEntitlement - daysUsed;
    }

    public boolean approveLeave(int leaveId) {
        // Only a Pending application can be approved (stops a double click / replayed link from
        // writing the leave days twice or approving something already rejected).
        String selectSql = "SELECT user_id, start_date, end_date, leave_type "
                + "FROM leave_application WHERE leave_id = ? AND status = 'Pending'";
        String updateLeaveSql = "UPDATE leave_application SET status = 'Approved', reviewed_date = NOW() "
                + "WHERE leave_id = ? AND status = 'Pending'";
        // The attendance table has NO unique key on (user_id, attendance_date), so the old
        // "INSERT ... ON DUPLICATE KEY UPDATE" never updated anything: it inserted a second row
        // for any day that already had one (the nightly event creates an 'Absent' row for every
        // intern). Update the existing row if there is one, otherwise insert.
        String updateAttendanceSql = "UPDATE attendance SET attendance_status = ? "
                + "WHERE user_id = ? AND attendance_date = ? AND clock_in IS NULL";
        String insertAttendanceSql = "INSERT INTO attendance (user_id, attendance_date, attendance_status) "
                + "SELECT ?, ?, ? FROM DUAL WHERE NOT EXISTS "
                + "(SELECT 1 FROM attendance WHERE user_id = ? AND attendance_date = ?)";
        // The nightly event only refreshes users.is_onfield once a day, so an Out Station leave
        // that is approved for today would not take effect until tomorrow.
        String onFieldSql = "UPDATE users SET is_onfield = 1 "
                + "WHERE user_id = ? AND CURDATE() BETWEEN ? AND ? AND DAYOFWEEK(CURDATE()) <> 6";
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            // 1. Fetch leave details
            int userId;
            Date startDate;
            Date endDate;
            String type;
            try (PreparedStatement psSelect = conn.prepareStatement(selectSql)) {
                psSelect.setInt(1, leaveId);
                try (ResultSet rs = psSelect.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return false;
                    }
                    userId = rs.getInt("user_id");
                    startDate = rs.getDate("start_date");
                    endDate = rs.getDate("end_date");
                    type = rs.getString("leave_type");
                }
            }

            // 2. Mark the application as Approved
            try (PreparedStatement psUpdate = conn.prepareStatement(updateLeaveSql)) {
                psUpdate.setInt(1, leaveId);
                if (psUpdate.executeUpdate() == 0) {
                    conn.rollback();
                    return false;
                }
            }

            // 3. Write the leave type into attendance for every working day in the range.
            //    The leave type is stored exactly as applied ("Personal", "Medical", "Out Station").
            LocalDate start = startDate.toLocalDate();
            LocalDate end = endDate.toLocalDate();
            try (PreparedStatement psUpd = conn.prepareStatement(updateAttendanceSql);
                    PreparedStatement psIns = conn.prepareStatement(insertAttendanceSql)) {
                for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
                    if (date.getDayOfWeek() == DayOfWeek.FRIDAY) {
                        continue;
                    }
                    Date sqlDate = Date.valueOf(date);

                    psUpd.setString(1, type);
                    psUpd.setInt(2, userId);
                    psUpd.setDate(3, sqlDate);
                    psUpd.executeUpdate();

                    psIns.setInt(1, userId);
                    psIns.setDate(2, sqlDate);
                    psIns.setString(3, type);
                    psIns.setInt(4, userId);
                    psIns.setDate(5, sqlDate);
                    psIns.executeUpdate();
                }
            }

            // 4. Out Station leave that covers today: switch the geofence exemption on right away
            if ("Out Station".equalsIgnoreCase(type)) {
                try (PreparedStatement psField = conn.prepareStatement(onFieldSql)) {
                    psField.setInt(1, userId);
                    psField.setDate(2, startDate);
                    psField.setDate(3, endDate);
                    psField.executeUpdate();
                }
            }

            conn.commit();
            return true;
        } catch (Exception e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }
            e.printStackTrace();
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
        return false;
    }

    public boolean rejectLeave(int leaveId) {
        String sql = "UPDATE leave_application SET status = 'Rejected', reviewed_date = NOW() "
                + "WHERE leave_id = ? AND status = 'Pending'";
        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, leaveId);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<LeaveApplication> getAllLeavesForSupervisor() {
        List<LeaveApplication> list = new ArrayList<>();

        String sql = "SELECT l.*, u.full_name "
                + "FROM leave_application l "
                + "JOIN users u ON l.user_id = u.user_id "
                + "ORDER BY CASE WHEN l.status = 'Pending' THEN 1 ELSE 2 END, l.applied_date DESC";

        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                LeaveApplication leave = new LeaveApplication();
                leave.setLeaveId(rs.getInt("leave_id"));
                leave.setUserId(rs.getInt("user_id"));
                leave.setInternName(rs.getString("full_name"));
                leave.setLeaveType(rs.getString("leave_type"));
                leave.setStartDate(rs.getDate("start_date"));
                leave.setEndDate(rs.getDate("end_date"));
                leave.setTotalDays(rs.getInt("total_days"));
                leave.setReason(rs.getString("reason"));
                leave.setDocs(rs.getString("docs"));
                leave.setStatus(rs.getString("status"));
                leave.setAppliedDate(rs.getTimestamp("applied_date"));
                leave.setReviewedDate(rs.getTimestamp("reviewed_date"));

                list.add(leave);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return list;
    }

}
