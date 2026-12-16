<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.*" %>
<%@ page import="model.User" %>
<%
    User user = (User) session.getAttribute("user");
    if (user == null || !"supervisor".equalsIgnoreCase(user.getRole())) {
        response.sendRedirect("login.jsp");
        return;
    }
    List<Map<String, Object>> summaryList = (List<Map<String, Object>>) request.getAttribute("summaryList");
    String startDate = request.getParameter("startDate") != null ? request.getParameter("startDate") : "";
    String endDate = request.getParameter("endDate") != null ? request.getParameter("endDate") : "";
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Supervisor - Attendance Summary</title>
    <%@ include file="snippets/supervisor-head.jspf" %>
</head>
<body>
    <%@ include file="includes/sidebar.jspf" %>

    <div class="main-content">
        <div class="container">
            <div class="header">
                <h2><i class="fa-solid fa-chart-pie"></i> Intern Attendance Summary & Reports</h2>
            </div>

            <!-- Filter Form -->
            <form method="GET" action="SupervisorReportServlet" class="filter-card">
                <div class="filter-group">
                    <label for="startDate">From:</label>
                    <input type="date" id="startDate" name="startDate" value="<%= startDate %>" class="filter-input">
                </div>
                <div class="filter-group">
                    <label for="endDate">To:</label>
                    <input type="date" id="endDate" name="endDate" value="<%= endDate %>" class="filter-input">
                </div>
                <button type="submit" class="btn btn-primary"><i class="fa-solid fa-filter"></i> Filter</button>
                <a href="SupervisorReportServlet" class="btn btn-outline"><i class="fa-solid fa-rotate-right"></i> Reset</a>
                <a href="SupervisorReportServlet?action=matrix&startDate=<%=startDate%>&endDate=<%=endDate%>" class="btn btn-outline" style="margin-left: auto;">
                    <i class="fa-solid fa-table-cells"></i> View Graphic Matrix
                </a>
            </form>

            <!-- Summary Table -->
            <div class="table-responsive">
                <table class="table">
                    <thead>
                        <tr>
                            <th>Full Name</th>
                            <th>Username</th>
                            <th>Attended Days</th>
                            <th>Late Days</th>
                            <th>Absent Days</th>
                            <th>Medical Leave</th>
                            <th>Personal Leave</th>
                            <th>Export PDF</th>
                        </tr>
                    </thead>
                    <tbody>
                        <% if (summaryList != null && !summaryList.isEmpty()) {
                            for (Map<String, Object> row : summaryList) { %>
                        <tr>
                            <td><strong><%= row.get("fullName") %></strong></td>
                            <td><%= row.get("username") %></td>
                            <td><span class="status-badge present"><%= row.get("attendedDays") %></span></td>
                            <td><span class="status-badge" style="background:#fff3cd; color:#856404;"><%= row.get("lateDays") %></span></td>
                            <td><span class="status-badge" style="background:#f8d7da; color:#721c24;"><%= row.get("absentDays") %></span></td>
                            <td><span class="status-badge" style="background:#cce5ff; color:#004085;"><%= row.get("medicalLeave") %></span></td>
                            <td><span class="status-badge" style="background:#e2e3e5; color:#383d41;"><%= row.get("personalLeave") %></span></td>
                            <td style="white-space: nowrap;">
                                <button type="button" class="btn btn-outline" style="padding:4px 10px; font-size:12px;"
                                        data-id="<%= row.get("userId") %>"
                                        data-name="<%= esc(String.valueOf(row.get("fullName"))) %>"
                                        data-start="<%= safeDate(startDate) %>"
                                        data-end="<%= safeDate(endDate) %>"
                                        onclick="openExport(this.dataset.id, this.dataset.name, this.dataset.start, this.dataset.end)">
                                    <i class="fa-solid fa-file-pdf"></i> Export
                                </button>
                            </td>
                        </tr>
                        <% } } else { %>
                        <tr>
                            <td colspan="8" style="text-align: center; color: #6c757d; padding: 20px;">No records found for the selected duration.</td>
                        </tr>
                        <% } %>
                    </tbody>
                </table>
            </div>
        </div>
    </div>
    <%@ include file="includes/exportDialog.jspf" %>
</body>
</html>