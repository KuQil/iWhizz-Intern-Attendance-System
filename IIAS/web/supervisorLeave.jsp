<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="model.User" %>
<%@ page import="model.LeaveApplication" %>
<%@ page import="java.util.List" %>
<%@ page import="java.text.SimpleDateFormat" %>
<%@ page import="dao.LeaveDAO" %>

<%
    User user = (User) session.getAttribute("user");
    if (user == null || !"supervisor".equalsIgnoreCase(user.getRole())) {
        response.sendRedirect("login.jsp");
        return;
    }

    LeaveDAO leaveDAO = new LeaveDAO();
    List<LeaveApplication> leaveList = leaveDAO.getAllLeavesForSupervisor();
    String success = request.getParameter("success");

    SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
    SimpleDateFormat timestampFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm");
    request.setAttribute("activeMenu", "leave");
%>

<!DOCTYPE html>
<html lang="en">
    <head>
        <meta charset="UTF-8">
        <title>Supervisor - Manage Leave Applications</title>
        <%@ include file="snippets/supervisor-head.jspf" %>

    </head>
    <body>

        <%@ include file="includes/sidebar.jspf" %>

        <!-- Main Content Wrapper -->
        <div class="main-content">
            <div class="container">
                <div class="header">
                    <h2><i class="fa-solid fa-clipboard-check"></i> Manage Intern Leave Applications</h2>
                </div>

                <% if ("approved".equals(success)) { %>
                <div class="alert-success">
                    <i class="fa-solid fa-circle-check"></i> Leave application approved successfully. Attendance records created!
                </div>
                <% } else if ("rejected".equals(success)) { %>
                <div class="alert-error">
                    <i class="fa-solid fa-circle-xmark"></i> Leave application rejected.
                </div>
                <% } %>

                <!-- Filter Card -->
                <div class="filter-card">
                    <div class="filter-group grow">
                        <label for="searchName"><i class="fa-solid fa-magnifying-glass"></i> Intern Name</label>
                        <input type="text" id="searchName" class="filter-input" placeholder="Search by name..." onkeyup="filterTable()">
                    </div>

                    <div class="filter-group">
                        <label for="filterStatus"><i class="fa-solid fa-filter"></i> Status</label>
                        <select id="filterStatus" class="filter-select" onchange="filterTable()">
                            <option value="">All Statuses</option>
                            <option value="Pending">Pending</option>
                            <option value="Approved">Approved</option>
                            <option value="Rejected">Rejected</option>
                        </select>
                    </div>

                    <div class="filter-group">
                        <label for="filterType"><i class="fa-solid fa-list-check"></i> Leave Type</label>
                        <select id="filterType" class="filter-select" onchange="filterTable()">
                            <option value="">All Types</option>
                            <option value="personal">Personal</option>
                            <option value="medical">Medical</option>
                            <option value="out station">Out Station</option>
                        </select>
                    </div>

                    <button type="button" class="btn btn-outline" onclick="resetFilters()"><i class="fa-solid fa-rotate-right"></i> Reset</button>
                    <span class="result-count" id="resultCount"></span>
                </div>

                <div class="table-responsive">
                    <table class="table" id="leaveTable">
                        <thead>
                            <tr>
                                <th>Leave ID</th>
                                <th>Intern Name</th>
                                <th>Type</th>
                                <th>Dates</th>
                                <th>Days</th>
                                <th>Reason</th>
                                <th>Attachment</th>
                                <th>Status</th>
                                <th>Action</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (leaveList != null && !leaveList.isEmpty()) {
                                    for (LeaveApplication leave : leaveList) {
                                        String badgeClass = "badge-pending";
                                        if ("Approved".equalsIgnoreCase(leave.getStatus()))
                                            badgeClass = "badge-approved";
                                        else if ("Rejected".equalsIgnoreCase(leave.getStatus()))
                                            badgeClass = "badge-rejected";
                            %>
                            <tr class="leave-row">
                                <td>#<%= leave.getLeaveId()%></td>
                                <td class="intern-name"><strong><%= leave.getInternName()%></strong></td>
                                <td class="leave-type"><%= leave.getLeaveType()%></td>
                                <td style="white-space: nowrap;">
                                    <%= dateFormat.format(leave.getStartDate())%> <br>
                                    <small>to <%= dateFormat.format(leave.getEndDate())%></small>
                                </td>
                                <td><%= leave.getTotalDays()%></td>
                                <td class="cell-wrap"><%= leave.getReason()%></td>
                                <td>
                                    <% if (leave.getDocs() != null && !leave.getDocs().trim().isEmpty()) {%>
                                    <a href="<%= leave.getDocs()%>" target="_blank" class="doc-link">
                                        <i class="fa-solid fa-file"></i> View
                                    </a>
                                    <% } else { %>
                                    <span class="cell-muted">None</span>
                                    <% }%>
                                </td>
                                <td>
                                    <span class="badge <%= badgeClass%> leave-status"><%= leave.getStatus()%></span>
                                </td>
                                <td class="action-cell">
                                    <% if ("Pending".equalsIgnoreCase(leave.getStatus())) {%>
                                    <a href="SupervisorLeaveServlet?action=approve&leaveId=<%= leave.getLeaveId()%>" 
                                       class="btn-action btn-approve"
                                       onclick="return confirm('Approve this leave application? Attendance entries will be created.');">
                                         <i class="fa-solid fa-check"></i> Approve
                                    </a>
                                    <a href="SupervisorLeaveServlet?action=reject&leaveId=<%= leave.getLeaveId()%>" 
                                       class="btn-action btn-reject"
                                       onclick="return confirm('Reject this leave application?');">
                                         <i class="fa-solid fa-xmark"></i> Reject
                                    </a>
                                    <% } else { %>
                                    <span class="cell-muted" style="font-size: 12px;">Processed</span>
                                    <% } %>
                                </td>
                            </tr>
                            <%  }
                            } else { %>
                            <tr>
                                <td colspan="9" style="text-align: center; color: #6c757d; padding: 20px;">
                                    No leave applications submitted yet.
                                </td>
                            </tr>
                            <% }%>

                            <!-- Hidden row displayed when filters match no results -->
                            <tr id="noResultsRow" style="display: none;">
                                <td colspan="9" style="text-align: center; color: #6c757d; padding: 20px;">
                                    No matching leave applications found.
                                </td>
                            </tr>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>

        <script>
            function filterTable() {
                const nameFilter = document.getElementById("searchName").value.toLowerCase().trim();
                const statusFilter = document.getElementById("filterStatus").value.toLowerCase().trim();
                const rows = document.querySelectorAll("#leaveTable tbody .leave-row");
                let visibleCount = 0;

                rows.forEach(row => {
                    const nameCell = row.querySelector(".intern-name");
                    const statusCell = row.querySelector(".leave-status");

                    const nameText = nameCell ? nameCell.textContent.toLowerCase() : "";
                    const statusText = statusCell ? statusCell.textContent.toLowerCase() : "";

                    const matchesName = nameText.includes(nameFilter);
                    const matchesStatus = statusFilter === "" || statusText === statusFilter;

                    if (matchesName && matchesStatus) {
                        row.style.display = "";
                        visibleCount++;
                    } else {
                        row.style.display = "none";
                    }
                });

                // Show "No matching records" message if all rows are hidden
                const noResultsRow = document.getElementById("noResultsRow");
                if (noResultsRow) {
                    noResultsRow.style.display = (visibleCount === 0 && rows.length > 0) ? "" : "none";
                }
            }

            function resetFilters() {
                document.getElementById("searchName").value = "";
                document.getElementById("filterStatus").value = "";
                filterTable();
            }
        </script>

        <script>
            // Leave-type filter on top of the name/status filters, plus the "Showing X of Y" counter
            (function () {
                var baseFilter = filterTable;
                var baseReset = resetFilters;

                filterTable = function () {
                    baseFilter();
                    var type = document.getElementById("filterType").value;
                    var rows = document.querySelectorAll("#leaveTable tbody .leave-row");
                    var visible = 0;

                    rows.forEach(function (row) {
                        var cell = row.querySelector(".leave-type");
                        var rowType = cell ? cell.textContent.trim().toLowerCase() : "";
                        if (type !== "" && rowType !== type) row.style.display = "none";
                        if (row.style.display !== "none") visible++;
                    });

                    var none = document.getElementById("noResultsRow");
                    if (none) none.style.display = (visible === 0 && rows.length > 0) ? "" : "none";
                    var out = document.getElementById("resultCount");
                    if (out) out.textContent = rows.length ? "Showing " + visible + " of " + rows.length : "";
                };

                resetFilters = function () {
                    document.getElementById("filterType").value = "";
                    baseReset();
                };

                filterTable();
            })();
        </script>
    </body>
</html>
