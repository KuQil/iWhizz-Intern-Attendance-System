<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="model.User" %>
<%@ page import="model.LeaveApplication" %>
<%@ page import="java.util.List" %>
<%@ page import="java.text.SimpleDateFormat" %>

<%
    // Session Guard Check
    User user = (User) session.getAttribute("user");
    if (user == null || !"intern".equals(user.getRole())) {
        response.sendRedirect("login.jsp");
        return;
    }

    // Retrieve data set by LeaveServlet.showHistory()
    List<LeaveApplication> leaveHistory = (List<LeaveApplication>) request.getAttribute("leaveHistory");
    Integer remainingLeave = (Integer) request.getAttribute("remainingLeave");
    
    if (remainingLeave == null) {
        remainingLeave = 0;
    }

    SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
    SimpleDateFormat timestampFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm");
%>

<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Leave History</title>
    <!-- FontAwesome icons for UI consistency -->
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.4.0/css/all.min.css">
    <link rel="stylesheet" href="css/intern.css">
</head>
<body>

<div class="app wide">
    
    <!-- Top Bar Navigation & Title -->
    <header class="app-bar">
        <a href="dashboard.jsp" class="icon-btn" aria-label="Back to dashboard">
            <i class="fa-solid fa-arrow-left"></i>
        </a>
        <div class="title">
            <h1>Leave Application History</h1>
            <p class="sub">Your leave requests and their status</p>
        </div>
    </header>

    <main class="app-body">

    <div class="filter-bar" style="justify-content: space-between; align-items: center;">
        <span class="chip">
            <i class="fa-solid fa-wallet"></i> Personal Leave: <%= remainingLeave %> Days Left
        </span>
        <a href="leave.jsp" class="btn btn-success">
            <i class="fa-solid fa-plus"></i> Apply Leave
        </a>
    </div>

    <!-- Filters -->
    <div class="filter-bar">
        <div class="filter-field">
            <label for="filterStatus">Status</label>
            <select id="filterStatus" onchange="filterLeave()">
                <option value="">All Status</option>
                <option value="pending">Pending</option>
                <option value="approved">Approved</option>
                <option value="rejected">Rejected</option>
            </select>
        </div>
        <div class="filter-field">
            <label for="filterType">Leave Type</label>
            <select id="filterType" onchange="filterLeave()">
                <option value="">All Types</option>
                <option value="personal">Personal</option>
                <option value="medical">Medical</option>
                <option value="out station">Out Station</option>
            </select>
        </div>
        <button type="button" class="btn btn-ghost" onclick="resetLeaveFilters()"><i class="fa-solid fa-rotate-right"></i> Reset</button>
        <span class="result-count" id="resultCount"></span>
    </div>

    <!-- Leave Records Table -->
    <div class="history-table-container">
        <table class="data-table" id="leaveTable">
            <thead>
                <tr>
                    <th>Applied Date</th>
                    <th>Type</th>
                    <th>Duration</th>
                    <th>Days</th>
                    <th>Reason</th>
                    <th>Attachment</th>
                    <th>Status</th>
                </tr>
            </thead>
            <tbody>
                <% if (leaveHistory != null && !leaveHistory.isEmpty()) { 
                    for (LeaveApplication leave : leaveHistory) { 
                        
                        String statusClass = "status-pending";
                        if ("Approved".equalsIgnoreCase(leave.getStatus())) {
                            statusClass = "status-approved";
                        } else if ("Rejected".equalsIgnoreCase(leave.getStatus())) {
                            statusClass = "status-rejected";
                        }
                %>
                <tr class="leave-row">
                    <td data-label="Applied"><%= leave.getAppliedDate() != null ? timestampFormat.format(leave.getAppliedDate()) : "-" %></td>
                    <td data-label="Type" class="leave-type"><strong><%= leave.getLeaveType() %></strong></td>
                    <td data-label="Duration" style="white-space: nowrap;">
                        <%= dateFormat.format(leave.getStartDate()) %> <br>
                        <small>to <%= dateFormat.format(leave.getEndDate()) %></small>
                    </td>
                    <td data-label="Days"><%= leave.getTotalDays() %> <%= leave.getTotalDays() > 1 ? "Days" : "Day" %></td>
                    <td data-label="Reason" style="max-width: 220px; word-break: break-word;"><%= leave.getReason() %></td>
                    <td data-label="Attachment">
                        <% if (leave.getDocs() != null && !leave.getDocs().trim().isEmpty()) { %>
                            <a href="<%= leave.getDocs() %>" target="_blank" class="cert-link">
                                <i class="fa-solid fa-file-arrow-down"></i> View File
                            </a>
                        <% } else { %>
                            <span class="cell-muted">None</span>
                        <% } %>
                    </td>
                    <td data-label="Status">
                        <span class="status-badge <%= statusClass %>">
                            <%= leave.getStatus() != null ? leave.getStatus() : "Pending" %>
                        </span>
                    </td>
                </tr>
                <%  } 
                   } else { %>
                <tr>
                    <td colspan="7" class="no-data">
                        <i class="fa-regular fa-folder-open fa-2x"></i><br><br>
                        No leave applications found.
                    </td>
                </tr>
                <% } %>
                <tr id="noResultsRow" style="display: none;">
                    <td colspan="7" class="no-data">No matching leave applications found.</td>
                </tr>
            </tbody>
        </table>
    </div>

    <a href="dashboard.jsp" class="link-back">
        <i class="fa-solid fa-arrow-left"></i> Back to Dashboard
    </a>

    </main>
</div>

<script>
    // Filter the list by status and leave type (runs in the browser, no reload)
    function filterLeave() {
        var status = document.getElementById("filterStatus").value;
        var type = document.getElementById("filterType").value;
        var rows = document.querySelectorAll("#leaveTable tbody tr.leave-row");
        var visible = 0;

        rows.forEach(function (row) {
            var badge = row.querySelector(".status-badge");
            var typeCell = row.querySelector(".leave-type");
            var rowStatus = badge ? badge.textContent.trim().toLowerCase() : "";
            var rowType = typeCell ? typeCell.textContent.trim().toLowerCase() : "";
            var show = (status === "" || rowStatus === status) && (type === "" || rowType === type);
            row.style.display = show ? "" : "none";
            if (show) visible++;
        });

        var none = document.getElementById("noResultsRow");
        if (none) none.style.display = (visible === 0 && rows.length > 0) ? "" : "none";
        var out = document.getElementById("resultCount");
        if (out) out.textContent = rows.length ? "Showing " + visible + " of " + rows.length : "";
    }

    function resetLeaveFilters() {
        document.getElementById("filterStatus").value = "";
        document.getElementById("filterType").value = "";
        filterLeave();
    }

    filterLeave();
</script>

</body>
</html>
