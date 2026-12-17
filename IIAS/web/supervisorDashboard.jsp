<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="java.util.List"%>
<%@page import="model.Attendance"%>
<%@page import="model.User"%>
<%
    List<Attendance> todayAttendance = (List<Attendance>) request.getAttribute("todayAttendanceList");
    User supervisor = (User) session.getAttribute("user");

    int totalPresent = 0;
    int totalLate = 0;

    if (todayAttendance != null) {
        for (Attendance a : todayAttendance) {
            if ("late".equalsIgnoreCase(a.getAttendanceStatus())) {
                totalLate++;
            } else if ("present".equalsIgnoreCase(a.getAttendanceStatus())) {
                totalPresent++;
            }
        }
    }
    request.setAttribute("activeMenu", "dashboard");
%>
<!DOCTYPE html>
<html>
    <head>
        <meta charset="UTF-8">
        <title>Supervisor Dashboard</title>
        <%@ include file="snippets/supervisor-head.jspf" %>
    </head>

    <body class="dashboard-layout">

        <%@ include file="includes/sidebar.jspf" %>

        <div class="main-content">
            <div class="container">

                <!-- Today's totals (counted from the table below) -->
                <div class="metrics-grid">
                    <div class="metric-box present">
                        <span class="metric-icon"><i class="fa-solid fa-user-check"></i></span>
                        <div><h3>Present</h3><p id="countPresent">0</p></div>
                    </div>
                    <div class="metric-box late">
                        <span class="metric-icon"><i class="fa-solid fa-user-clock"></i></span>
                        <div><h3>Late</h3><p id="countLate">0</p></div>
                    </div>
                    <div class="metric-box absent">
                        <span class="metric-icon"><i class="fa-solid fa-user-xmark"></i></span>
                        <div><h3>Absent</h3><p id="countAbsent">0</p></div>
                    </div>
                    <div class="metric-box leave">
                        <span class="metric-icon"><i class="fa-solid fa-plane-departure"></i></span>
                        <div><h3>Leave / Out Station</h3><p id="countLeave">0</p></div>
                    </div>
                </div>

                <div class="record-card">
                    <h1><i class="fa-solid fa-calendar-day"></i> Today's Intern Attendance</h1>

                    <div class="filter-section">
                        <div class="filter-group grow">
                            <label for="searchName"><i class="fa-solid fa-magnifying-glass"></i> Intern Name</label>
                            <input type="text" id="searchName" class="filter-input" placeholder="Search by name..." oninput="filterToday()">
                        </div>
                        <div class="filter-group">
                            <label for="filterStatus"><i class="fa-solid fa-filter"></i> Status</label>
                            <select id="filterStatus" class="filter-select" onchange="filterToday()">
                                <option value="">All Status</option>
                                <option value="present">Present</option>
                                <option value="late">Late</option>
                                <option value="absent">Absent</option>
                                <option value="out station">Out Station</option>
                                <option value="personal">Personal Leave</option>
                                <option value="medical">Medical Leave</option>
                            </select>
                        </div>
                        <button type="button" class="btn btn-outline" onclick="resetToday()"><i class="fa-solid fa-rotate-right"></i> Reset</button>
                        <span class="result-count" id="resultCount"></span>
                    </div>

                    <div class="table-wrapper">
                        <table id="attendanceTable">
                            <thead>
                                <tr>
                                    <th>Intern Name</th>
                                    <th>Clock In Time</th>
                                    <th>Verification Selfie</th>
                                    <th>Status</th>
                                </tr>
                            </thead>
                            <tbody>
                                <%
                                    if (todayAttendance != null && !todayAttendance.isEmpty()) {
                                        for (Attendance attendance : todayAttendance) {
                                            String status = (attendance.getAttendanceStatus() != null) ? attendance.getAttendanceStatus().toLowerCase() : "present";
                                            String imgIn = attendance.getSelfiePathIn();
                                %>
                                <tr class="attendance-row">
                                    <td class="intern-name"><strong><%= (attendance.getUserName() != null) ? attendance.getUserName() : "Unknown Intern"%></strong></td>
                                    <td><%= (attendance.getClockIn() != null) ? attendance.getClockIn().toString().substring(11, 16) : "-"%></td>
                                    <td>
                                        <% if (imgIn != null && !imgIn.trim().isEmpty()) {%>
                                        <img src="<%= imgIn%>" alt="Selfie" class="selfie-thumb" onclick="window.open(this.src)">
                                        <% } else { %>
                                        <span class="no-img">No Image</span>
                                        <% }%>
                                    </td>
                                    <td>
                                        <span class="status-badge <%= status%>">
                                            <%= status%>
                                        </span>
                                    </td>
                                </tr>
                                <%
                                    }
                                } else {
                                %>
                                <tr>
                                    <td colspan="4" style="color: #999999; padding: 40px; text-align: center;">
                                        No intern attendance submissions recorded for today yet.
                                    </td>
                                </tr>
                                <%  }%>

                                <!-- Hidden row displayed when filters match no results -->
                                <tr id="noResultsRow" style="display: none;">
                                    <td colspan="4" style="text-align: center; color: #6c757d; padding: 28px;">
                                        No matching interns found.
                                    </td>
                                </tr>
                            </tbody>
                        </table>
                    </div>

                </div> 
            </div>
        </div>

        <script>
            // Count today's statuses from the rows already on the page
            (function () {
                var rows = document.querySelectorAll("#attendanceTable tbody tr.attendance-row");
                var present = 0, late = 0, absent = 0, leave = 0;

                rows.forEach(function (row) {
                    var badge = row.querySelector(".status-badge");
                    var s = badge ? badge.textContent.trim().toLowerCase() : "";
                    if (s === "present") present++;
                    else if (s === "late") late++;
                    else if (s === "absent") absent++;
                    else leave++;
                });

                document.getElementById("countPresent").textContent = present;
                document.getElementById("countLate").textContent = late;
                document.getElementById("countAbsent").textContent = absent;
                document.getElementById("countLeave").textContent = leave;
                filterToday();
            })();

            function filterToday() {
                var name = document.getElementById("searchName").value.toLowerCase().trim();
                var status = document.getElementById("filterStatus").value;
                var rows = document.querySelectorAll("#attendanceTable tbody tr.attendance-row");
                var visible = 0;

                rows.forEach(function (row) {
                    var nameCell = row.querySelector(".intern-name");
                    var badge = row.querySelector(".status-badge");
                    var rowName = nameCell ? nameCell.textContent.toLowerCase() : "";
                    var rowStatus = badge ? badge.textContent.trim().toLowerCase() : "";
                    var show = rowName.indexOf(name) !== -1 && (status === "" || rowStatus === status);
                    row.style.display = show ? "" : "none";
                    if (show) visible++;
                });

                var none = document.getElementById("noResultsRow");
                if (none) none.style.display = (visible === 0 && rows.length > 0) ? "" : "none";
                var count = document.getElementById("resultCount");
                if (count) count.textContent = rows.length ? "Showing " + visible + " of " + rows.length : "";
            }

            function resetToday() {
                document.getElementById("searchName").value = "";
                document.getElementById("filterStatus").value = "";
                filterToday();
            }
        </script>
    </body>
</html>
