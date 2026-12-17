<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="java.util.List"%>
<%@page import="java.util.Set"%>
<%@page import="java.util.HashSet"%>
<%@page import="model.Attendance"%>
<%
    List<Attendance> allRecords = (List<Attendance>) request.getAttribute("allRecordsList");

    // Extract unique intern names dynamically to populate the dropdown filter
    Set<String> uniqueNames = new HashSet<>();
    if (allRecords != null) {
        for (Attendance a : allRecords) {
            if (a.getUserName() != null) {
                uniqueNames.add(a.getUserName());
            }
        }
    }
    request.setAttribute("activeMenu", "records");
%>
<!DOCTYPE html>
<html>
    <head>
        <meta charset="UTF-8">
        <title>All Attendance Logs</title>
        <%@ include file="snippets/supervisor-head.jspf" %>
    </head>

    <body class="dashboard-layout">

        <%@ include file="includes/sidebar.jspf" %>

        <div class="main-content">
            <div class="container">

                <div class="record-card">
                    <h1><i class="fa-solid fa-folder-open"></i> Master Attendance Logs</h1>

                    <div class="filter-section">
                        <div class="filter-group">
                            <label for="nameFilter"><i class="fa-solid fa-user"></i> Filter by Intern</label>
                            <select id="nameFilter" onchange="filterTable()" class="filter-select">
                                <option value="">-- All Interns --</option>
                                <% for (String name : uniqueNames) {%>
                                <option value="<%= name.toLowerCase()%>"><%= name%></option>
                                <% } %>
                            </select>
                        </div>

                        <div class="filter-group">
                            <label for="dateFilter"><i class="fa-regular fa-calendar"></i> Filter by Date</label>
                            <input type="date" id="dateFilter" onchange="filterTable()" class="filter-input">
                        </div>

                        <div class="filter-group">
                            <label for="statusFilter"><i class="fa-solid fa-filter"></i> Filter by Status</label>
                            <select id="statusFilter" onchange="filterTable()" class="filter-select">
                                <option value="">All Status</option>
                                <option value="present">Present</option>
                                <option value="late">Late</option>
                                <option value="absent">Absent</option>
                                <option value="out station">Out Station</option>
                                <option value="personal">Personal Leave</option>
                                <option value="medical">Medical Leave</option>
                            </select>
                        </div>

                        <button type="button" onclick="resetFilters()" class="btn btn-outline"><i class="fa-solid fa-rotate-right"></i> Clear Filters</button>
                        <span class="result-count" id="resultCount"></span>
                    </div>

                    <div class="table-wrapper">
                        <table id="masterAttendanceTable">
                            <thead>
                                <tr>
                                    <th>Date</th>
                                    <th>Intern Name</th>
                                    <th>Clock In</th>
                                    <th>Verification Selfie</th>
                                    <th>Clock Out</th>
                                    <th>Status</th>
                                </tr>
                            </thead>
                            <tbody>
                                <%
                                    if (allRecords != null && !allRecords.isEmpty()) {
                                        for (Attendance attendance : allRecords) {
                                            String dateStr = (attendance.getAttendanceDate() != null) ? attendance.getAttendanceDate().toString() : "";
                                            String status = (attendance.getAttendanceStatus() != null) ? attendance.getAttendanceStatus().toLowerCase() : "present";
                                            String imgIn = attendance.getSelfiePathIn();
                                %>
                                <tr data-name="<%= (attendance.getUserName() != null) ? attendance.getUserName().toLowerCase() : ""%>" data-date="<%= dateStr%>">
                                    <td style="white-space: nowrap;"><%= dateStr%></td>
                                    <td><strong><%= (attendance.getUserName() != null) ? attendance.getUserName() : "Unknown"%></strong></td>
                                    <td><%= (attendance.getClockIn() != null) ? attendance.getClockIn().toString().substring(11, 16) : "-"%></td>
                                    <td>
                                        <% if (imgIn != null && !imgIn.trim().isEmpty()) {%>
                                        <img src="<%= imgIn%>" alt="Selfie" class="selfie-thumb" onclick="window.open(this.src)">
                                        <% } else { %>
                                        <span class="no-img">No Image</span>
                                        <% }%>
                                    </td>
                                    <td><%= (attendance.getClockOut() != null) ? attendance.getClockOut().toString().substring(11, 16) : "-"%></td>
                                    <td>
                                        <span class="status-badge <%= status%>"><%= status%></span>
                                    </td>
                                </tr>
                                <%
                                    }
                                } else {
                                %>
                                <tr>
                                    <td colspan="6" style="color: #999999; padding: 40px; text-align: center;">No system records found.</td>
                                </tr>
                                <% }%>
                            </tbody>
                        </table>
                    </div>
                </div> 
            </div>
        </div>

        <script>
            function filterTable() {
                let selectedName = document.getElementById("nameFilter").value;
                let selectedDate = document.getElementById("dateFilter").value;
                let rows = document.querySelectorAll("#masterAttendanceTable tbody tr");

                rows.forEach(row => {
                    // Skip 'No records found' placeholder row
                    if (row.cells.length === 1)
                        return;

                    intName = row.dataset.name;
                    attDate = row.dataset.date;

                    let nameMatches = (selectedName === "" || intName === selectedName);
                    let dateMatches = (selectedDate === "" || attDate === selectedDate);

                    if (nameMatches && dateMatches) {
                        row.style.display = "";
                    } else {
                        row.style.display = "none";
                    }
                });
            }

            function resetFilters() {
                document.getElementById("nameFilter").value = "";
                document.getElementById("dateFilter").value = "";
                filterTable();
            }
        </script>

        <script>
            // Status filter on top of the intern/date filters, plus the "Showing X of Y" counter
            (function () {
                var baseFilter = filterTable;
                var baseReset = resetFilters;

                filterTable = function () {
                    baseFilter();
                    var status = document.getElementById("statusFilter").value;
                    var rows = document.querySelectorAll("#masterAttendanceTable tbody tr[data-date]");
                    var visible = 0;

                    rows.forEach(function (row) {
                        var badge = row.querySelector(".status-badge");
                        var rowStatus = badge ? badge.textContent.trim().toLowerCase() : "";
                        if (status !== "" && rowStatus !== status) row.style.display = "none";
                        if (row.style.display !== "none") visible++;
                    });

                    var out = document.getElementById("resultCount");
                    if (out) out.textContent = rows.length ? "Showing " + visible + " of " + rows.length : "";
                };

                resetFilters = function () {
                    document.getElementById("statusFilter").value = "";
                    baseReset();
                };

                filterTable();
            })();
        </script>
    </body>
</html>
