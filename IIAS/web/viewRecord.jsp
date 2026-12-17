<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="java.util.List"%>
<%@page import="model.Attendance"%>
<%
    List<Attendance> attendanceList = (List<Attendance>) request.getAttribute("attendanceList");
%>
<!DOCTYPE html>
<html>
    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>Attendance Records</title>
        <link rel="stylesheet" href="css/intern.css">
        <link rel="stylesheet" href="css/viewRecord.css">
        <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.5.2/css/all.min.css">
    </head>

    <body>

        <div class="app wide">
            <header class="app-bar">
                <a href="dashboard.jsp" class="icon-btn" aria-label="Back to dashboard">
                    <i class="fa-solid fa-arrow-left"></i>
                </a>
                <div class="title">
                    <h1>Attendance Records</h1>
                    <p class="sub">Your clock-in history and comments</p>
                </div>
            </header>

            <main class="app-body">

                <!-- Filters -->
                <div class="filter-bar">
                    <div class="filter-field">
                        <label for="monthFilter">Month</label>
                        <select id="monthFilter">
                            <option value="">All Months</option>
                            <option value="01">January</option>
                            <option value="02">February</option>
                            <option value="03">March</option>
                            <option value="04">April</option>
                            <option value="05">May</option>
                            <option value="06">June</option>
                            <option value="07">July</option>
                            <option value="08">August</option>
                            <option value="09">September</option>
                            <option value="10">October</option>
                            <option value="11">November</option>
                            <option value="12">December</option>
                        </select>
                    </div>
                    <div class="filter-field">
                        <label for="statusFilter">Status</label>
                        <select id="statusFilter">
                            <option value="">All Status</option>
                            <option value="present">Present</option>
                            <option value="late">Late</option>
                            <option value="absent">Absent</option>
                            <option value="out station">Out Station</option>
                            <option value="personal">Personal Leave</option>
                            <option value="medical">Medical Leave</option>
                        </select>
                    </div>
                    <button type="button" class="btn btn-ghost" id="resetFilters"><i class="fa-solid fa-rotate-right"></i> Reset</button>
                    <span class="result-count" id="resultCount"></span>
                </div>

                <!-- Wrapped in a form to allow submitting comments to your server -->
                <form action="UpdateAttendanceCommentServlet" method="post">
                    <div class="table-wrapper">
                        <table class="data-table" id="attendanceTable">
                            <thead>
                                <tr>
                                    <th>Date</th>
                                    <th>Clock In</th>
                                    <th>Selfie In</th>
                                    <th>Clock Out</th>
                                    <th>Selfie Out</th>
                                    <th>Status</th>
                                    <th>Comment</th>
                                </tr>
                            </thead>
                            <tbody>
                                <%
                                    if (attendanceList != null && !attendanceList.isEmpty()) {
                                        for (Attendance attendance : attendanceList) {
                                            String dateStr = (attendance.getAttendanceDate() != null) ? attendance.getAttendanceDate().toString() : "";
                                            String monthValue = (dateStr.length() >= 7) ? dateStr.substring(5, 7) : "";
                                            String status = (attendance.getAttendanceStatus() != null) ? attendance.getAttendanceStatus().toLowerCase() : "present";

                                            String imgIn = attendance.getSelfiePathIn(); 
                                            String imgOut = attendance.getSelfiePathOut(); 
                                            
                                            // Handle null values so they don't print "null" inside the text box
                                            String commentIn = (attendance.getComment() != null) ? attendance.getComment() : "";
                                %>
                                <tr data-month="<%= monthValue%>">
                                    <td data-label="Date" style="white-space: nowrap;"><strong><%= dateStr%></strong></td>
                                    <td data-label="Clock In"><%= (attendance.getClockIn() != null) ? attendance.getClockIn() : "-"%></td>
                                    <td data-label="Selfie In">
                                        <% if (imgIn != null && !imgIn.trim().isEmpty()) {%>
                                        <img src="<%= imgIn%>" alt="Selfie In" class="selfie-thumb" onclick="window.open(this.src)">
                                        <% } else { %>
                                        <span class="no-img">No Image</span>
                                        <% }%>
                                    </td>
                                    <td data-label="Clock Out"><%= (attendance.getClockOut() != null) ? attendance.getClockOut() : "-"%></td>
                                    <td data-label="Selfie Out">
                                        <% if (imgOut != null && !imgOut.trim().isEmpty()) {%>
                                        <img src="<%= imgOut%>" alt="Selfie Out" class="selfie-thumb" onclick="window.open(this.src)">
                                        <% } else { %>
                                        <span class="no-img">No Image</span>
                                        <% }%>
                                    </td>
                                    <td data-label="Status">
                                        <span class="status-badge <%= status%>">
                                            <%= status%>
                                        </span>
                                    </td>
                                    <td data-label="Comment" class="comment-cell">
                                        <!-- Hidden input tracks the row target while the text box lets users edit -->
                                        <input type="hidden" name="attendanceId" value="<%= attendance.getAttendanceId() %>">
                                        <input type="text" name="comment_<%= attendance.getAttendanceId() %>" value="<%= commentIn %>" class="editable-comment" placeholder="Add a comment...">
                                    </td>
                                </tr>
                                <%
                                        }
                                    } else {
                                %>
                                <tr>
                                    <!-- Updated column span from 6 to 7 to match layout -->
                                    <td colspan="7" class="no-data">No attendance records found.</td>
                                </tr>
                                <%  }%>
                                <tr id="noResultsRow" style="display: none;">
                                    <td colspan="7" class="no-data">No matching records found.</td>
                                </tr>
                            </tbody>
                        </table>
                    </div>

                    <% if (attendanceList != null && !attendanceList.isEmpty()) { %>
                    <div class="save-bar">
                        <button type="submit" class="save-btn"><i class="fa-solid fa-floppy-disk"></i> Save Comments</button>
                    </div>
                    <% } %>
                </form>

            </main> 
        </div>

        <script>
            let filterElement = document.getElementById("monthFilter");
            if (filterElement) {
                filterElement.addEventListener("change", function () {
                    let selectedMonth = this.value;
                    let rows = document.querySelectorAll("#attendanceTable tbody tr");

                    rows.forEach(function (row) {
                        if (row.cells.length === 1)
                            return;

                        if (selectedMonth === "" || row.dataset.month === selectedMonth) {
                            row.style.display = "";
                        } else {
                            row.style.display = "none";
                        }
                    });
                });
            }
        </script>

        <script>
            // Month + status filters together, plus the "Showing X of Y" counter.
            // Runs after the month handler above, so it has the final say on which rows show.
            (function () {
                var month = document.getElementById("monthFilter");
                var status = document.getElementById("statusFilter");

                function apply() {
                    var rows = document.querySelectorAll("#attendanceTable tbody tr[data-month]");
                    var visible = 0;

                    rows.forEach(function (row) {
                        var badge = row.querySelector(".status-badge");
                        var rowStatus = badge ? badge.textContent.trim().toLowerCase() : "";
                        var show = (month.value === "" || row.dataset.month === month.value)
                                && (status.value === "" || rowStatus === status.value);
                        row.style.display = show ? "" : "none";
                        if (show) visible++;
                    });

                    var none = document.getElementById("noResultsRow");
                    if (none) none.style.display = (visible === 0 && rows.length > 0) ? "" : "none";
                    var out = document.getElementById("resultCount");
                    if (out) out.textContent = rows.length ? "Showing " + visible + " of " + rows.length : "";
                }

                month.addEventListener("change", apply);
                status.addEventListener("change", apply);
                document.getElementById("resetFilters").addEventListener("click", function () {
                    month.value = "";
                    status.value = "";
                    apply();
                });
                apply();
            })();
        </script>

    </body>
</html>
