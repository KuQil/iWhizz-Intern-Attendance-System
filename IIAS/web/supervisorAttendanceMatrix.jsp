<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.*" %>
<%@ page import="java.time.*" %>
<%@ page import="model.User" %>
<%@ page import="dao.UserDAO" %>
<%@ page import="dao.AttendanceDAO" %>
<%
    User user = (User) session.getAttribute("user");
    if (user == null || !"supervisor".equalsIgnoreCase(user.getRole())) {
        response.sendRedirect("login.jsp");
        return;
    }

    // Default to current year and month if not provided
    LocalDate now = LocalDate.now();
    int year = request.getParameter("year") != null ? Integer.parseInt(request.getParameter("year")) : now.getYear();
    int month = request.getParameter("month") != null ? Integer.parseInt(request.getParameter("month")) : now.getMonthValue();

    YearMonth yearMonth = YearMonth.of(year, month);
    int daysInMonth = yearMonth.lengthOfMonth();

    UserDAO userDAO = new UserDAO();
    AttendanceDAO attendanceDAO = new AttendanceDAO();
    List<User> internsList = userDAO.getAllActiveInterns();
    
    request.setAttribute("activeMenu", "attendance_summary");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Supervisor - Attendance Graphic Matrix</title>
    <%@ include file="snippets/supervisor-head.jspf" %>
</head>
<body>
    <%@ include file="includes/sidebar.jspf" %>

    <div class="main-content">
        <div class="container">
            <div class="header">
                <h2><i class="fa-solid fa-table-cells"></i> Attendance Graphic Matrix</h2>
                <a href="SupervisorReportServlet" class="btn btn-outline"><i class="fa-solid fa-list"></i> Summary Table View</a>
            </div>

            <!-- Month & Year Filter Form -->
            <form method="GET" action="SupervisorReportServlet" class="filter-card">
                <input type="hidden" name="action" value="matrix">
                <div class="filter-group">
                    <label for="year"><i class="fa-regular fa-calendar"></i> Year</label>
                    <select id="year" name="year" class="filter-select">
                        <% for (int y = 25; y <= 30; y++) { 
                            int fullYear = 2000 + y; %>
                            <option value="<%= fullYear %>" <%= (fullYear == year) ? "selected" : "" %>><%= fullYear %></option>
                        <% } %>
                    </select>
                </div>
                <div class="filter-group">
                    <label for="month"><i class="fa-regular fa-calendar-days"></i> Month</label>
                    <select id="month" name="month" class="filter-select">
                        <% String[] months = {"January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"};
                           for (int m = 1; m <= 12; m++) { %>
                            <option value="<%= m %>" <%= (m == month) ? "selected" : "" %>><%= months[m-1] %></option>
                        <% } %>
                    </select>
                </div>
                <button type="submit" class="btn btn-primary"><i class="fa-solid fa-filter"></i> Apply Filter</button>
                <div class="filter-group grow">
                    <label for="searchName"><i class="fa-solid fa-magnifying-glass"></i> Intern Name</label>
                    <input type="text" id="searchName" class="filter-input" placeholder="Search by name..." oninput="filterMatrix()">
                </div>
            </form>

            <!-- Color Legend -->
            <div class="legend-container">
                <span><span class="legend-box status-present"></span> Present / Outstation (P)</span>
                <span><span class="legend-box status-late"></span> Late (L)</span>
                <span><span class="legend-box status-absent"></span> Absent / Unclocked Outstation (A)</span>
                <span><span class="legend-box status-medical"></span> Medical Leave (ML)</span>
                <span><span class="legend-box status-personal"></span> Personal Leave (PL)</span>
                <span><span class="legend-box status-empty is-off"></span> Friday / no record</span>
            </div>

            <!-- Matrix Table -->
            <div class="matrix-table-wrapper">
                <table class="matrix-table" id="matrixTable">
                    <thead>
                        <tr>
                            <th class="name-col">Intern Name</th>
                            <% for (int day = 1; day <= daysInMonth; day++) { %>
                                <th><%= day %></th>
                            <% } %>
                        </tr>
                    </thead>
                    <tbody>
                        <% if (internsList != null && !internsList.isEmpty()) {
                            for (User intern : internsList) {
                                // Fetch month history map for this intern: Key = Day of month, Value = Status string
                                Map<Integer, String> dailyStatus = attendanceDAO.getMonthlyAttendanceMap(intern.getUserId(), year, month);
                        %>
                        <tr class="matrix-row">
                            <td class="name-col"><%= intern.getFullName() %></td>
                            <% for (int day = 1; day <= daysInMonth; day++) {
                                String status = dailyStatus.getOrDefault(day, "");
                                String cssClass = "status-empty";
                                String shortCode = "-";

                                if ("Present".equalsIgnoreCase(status) || "Out Station".equalsIgnoreCase(status) || "Outstation".equalsIgnoreCase(status)) {
                                    cssClass = "status-present";
                                    shortCode = "P";
                                } else if ("Late".equalsIgnoreCase(status)) {
                                    cssClass = "status-late";
                                    shortCode = "L";
                                } else if ("Absent".equalsIgnoreCase(status)) {
                                    cssClass = "status-absent";
                                    shortCode = "A";
                                } else if ("Medical".equalsIgnoreCase(status) || "Medical Leave".equalsIgnoreCase(status)) {
                                    cssClass = "status-medical";
                                    shortCode = "ML";
                                } else if ("Personal".equalsIgnoreCase(status) || "Personal Leave".equalsIgnoreCase(status)) {
                                    cssClass = "status-personal";
                                    shortCode = "PL";
                                }
                            %>
                                <td class="<%= cssClass %>" title="Day <%= day %>: <%= status.isEmpty() ? "No Record" : status %>">
                                    <%= shortCode %>
                                </td>
                            <% } %>
                        </tr>
                        <%  } 
                           } else { %>
                        <tr>
                            <td colspan="<%= daysInMonth + 1 %>" style="text-align: center; padding: 20px; color: #6c757d;">No active interns found.</td>
                        </tr>
                        <% } %>
                    </tbody>
                </table>
            </div>
        </div>
    </div>

    <script>
        // Shade Fridays (the weekly off day) in the header and in empty cells
        (function () {
            var year = parseInt(document.getElementById("year").value, 10);
            var month = parseInt(document.getElementById("month").value, 10);
            var table = document.getElementById("matrixTable");
            if (!table) return;

            var headCells = table.querySelectorAll("thead th");
            var fridayCols = [];
            for (var i = 1; i < headCells.length; i++) {
                var day = parseInt(headCells[i].textContent.trim(), 10);
                if (new Date(year, month - 1, day).getDay() === 5) {
                    fridayCols.push(i);
                    headCells[i].classList.add("is-off");
                }
            }

            table.querySelectorAll("tbody tr.matrix-row").forEach(function (row) {
                fridayCols.forEach(function (col) {
                    var cell = row.cells[col];
                    if (cell && cell.classList.contains("status-empty")) cell.classList.add("is-off");
                });
            });
        })();

        // Quick name search (does not reload the page)
        function filterMatrix() {
            var q = document.getElementById("searchName").value.toLowerCase().trim();
            document.querySelectorAll("#matrixTable tbody tr.matrix-row").forEach(function (row) {
                var name = row.cells[0].textContent.toLowerCase();
                row.style.display = name.indexOf(q) !== -1 ? "" : "none";
            });
        }
    </script>
</body>
</html>
