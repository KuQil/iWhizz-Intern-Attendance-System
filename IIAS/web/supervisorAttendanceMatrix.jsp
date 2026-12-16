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
    <style>
        .matrix-table-wrapper { overflow-x: auto; margin-top: 20px; }
        .matrix-table { border-collapse: collapse; width: 100%; font-size: 12px; }
        .matrix-table th, .matrix-table td { border: 1px solid #dee2e6; text-align: center; padding: 6px; }
        .matrix-table th { background-color: #f8f9fa; position: sticky; top: 0; z-index: 2; }
        .matrix-table th.name-col { position: left; left: 0; background-color: #f8f9fa; z-index: 3; text-align: left; min-width: 150px; }
        .matrix-table td.name-col { position: left; left: 0; background-color: #ffffff; z-index: 1; text-align: left; font-weight: bold; }
        
        /* Status Colors */
        .status-present { background-color: #d4edda; color: #155724; } /* Green: Present / Outstation with clock-in */
        .status-late { background-color: #fff3cd; color: #856404; }    /* Yellow: Late */
        .status-absent { background-color: #f8d7da; color: #721c24; }  /* Red: Absent / Outstation without clock-in */
        .status-medical { background-color: #cce5ff; color: #004085; }   /* Blue: Medical Leave */
        .status-personal { background-color: #e2e3e5; color: #383d41; }/* Grey: Personal Leave */
        .status-empty { background-color: #ffffff; color: #ccc; }       /* No record / Future date */

        .legend-box { display: inline-block; width: 15px; height: 15px; margin-right: 5px; vertical-align: middle; border-radius: 3px; }
        .legend-container { display: flex; gap: 15px; margin-top: 15px; flex-wrap: wrap; font-size: 13px; align-items: center; }
    </style>
</head>
<body>
    <%@ include file="includes/sidebar.jspf" %>

    <div class="main-content">
        <div class="container">
            <div class="header">
                <h2><i class="fa-solid fa-table-cells"></i> Attendance Graphic Matrix</h2>
            </div>

            <!-- Month & Year Filter Form -->
            <form method="GET" action="SupervisorReportServlet" class="filter-card">
                <input type="hidden" name="action" value="matrix">
                <div class="filter-group">
                    <label for="year">Year:</label>
                    <select id="year" name="year" class="filter-input">
                        <% for (int y = 25; y <= 30; y++) { 
                            int fullYear = 2000 + y; %>
                            <option value="<%= fullYear %>" <%= (fullYear == year) ? "selected" : "" %>><%= fullYear %></option>
                        <% } %>
                    </select>
                </div>
                <div class="filter-group">
                    <label for="month">Month:</label>
                    <select id="month" name="month" class="filter-input">
                        <% String[] months = {"January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"};
                           for (int m = 1; m <= 12; m++) { %>
                            <option value="<%= m %>" <%= (m == month) ? "selected" : "" %>><%= months[m-1] %></option>
                        <% } %>
                    </select>
                </div>
                <button type="submit" class="btn btn-primary"><i class="fa-solid fa-filter"></i> Apply Filter</button>
                <a href="SupervisorReportServlet" class="btn btn-outline"><i class="fa-solid fa-list"></i> Summary Table View</a>
            </form>

            <!-- Color Legend -->
            <div class="legend-container">
                <span><span class="legend-box status-present"></span> Present / Outstation</span>
                <span><span class="legend-box status-late"></span> Late</span>
                <span><span class="legend-box status-absent"></span> Absent / Unclocked Outstation</span>
                <span><span class="legend-box status-medical"></span> Medical Leave</span>
                <span><span class="legend-box status-personal"></span> Personal Leave</span>
            </div>

            <!-- Matrix Table -->
            <div class="matrix-table-wrapper">
                <table class="matrix-table">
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
                        <tr>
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
</body>
</html>