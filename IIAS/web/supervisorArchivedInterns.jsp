<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="model.User" %>
<%@ page import="java.util.List" %>

<%
    User user = (User) session.getAttribute("user");
    if (user == null || !"supervisor".equalsIgnoreCase(user.getRole())) {
        response.sendRedirect("login.jsp");
        return;
    }

    @SuppressWarnings("unchecked")
    List<User> internsList = (List<User>) request.getAttribute("internsList");
    if (internsList == null) {
        // opened directly: go through the servlet so the list is loaded
        response.sendRedirect("SupervisorInternManagementServlet?action=archived");
        return;
    }
    String success = request.getParameter("success");
    String error = request.getParameter("error");
    request.setAttribute("activeMenu", "archived");
%>

<!DOCTYPE html>
<html lang="en">
    <head>
        <meta charset="UTF-8">
        <title>Supervisor - Archived Interns</title>
        <%@ include file="snippets/supervisor-head.jspf" %>
    </head>
    <body>

        <%@ include file="includes/sidebar.jspf" %>

        <div class="main-content">
            <div class="container">
                <div class="header">
                    <h2><i class="fa-solid fa-box-archive"></i> Archived Interns</h2>
                    <a href="SupervisorInternManagementServlet" class="btn btn-outline"><i class="fa-solid fa-users"></i> Active Interns</a>
                </div>

                <% if ("restored".equals(success)) { %>
                <div class="alert-success">
                    <i class="fa-solid fa-circle-check"></i> Intern account restored. They can log in again.
                </div>
                <% } else if ("restore_failed".equals(error)) { %>
                <div class="alert-error">
                    <i class="fa-solid fa-circle-xmark"></i> Failed to restore intern account. Please try again.
                </div>
                <% } else if ("invalid".equals(error)) { %>
                <div class="alert-error">
                    <i class="fa-solid fa-circle-xmark"></i> Invalid request.
                </div>
                <% } %>

                <div class="filter-card">
                    <div class="filter-group grow">
                        <label for="searchName"><i class="fa-solid fa-magnifying-glass"></i> Intern Name</label>
                        <input type="text" id="searchName" class="filter-input" placeholder="Search by name or username..." onkeyup="filterTable()">
                    </div>
                    <button type="button" class="btn btn-outline" onclick="resetFilters()"><i class="fa-solid fa-rotate-right"></i> Reset</button>
                    <span class="result-count" id="resultCount"></span>
                </div>

                <div class="table-responsive">
                    <table class="table" id="internsTable">
                        <thead>
                            <tr>
                                <th>Full Name</th>
                                <th>Username</th>
                                <th>Internship Period</th>
                                <th>Status</th>
                                <th>Actions</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (!internsList.isEmpty()) {
                                    for (User intern : internsList) {
                            %>
                            <tr class="intern-row">
                                <td class="intern-name"><strong><%= esc(intern.getFullName())%></strong></td>
                                <td><%= esc(intern.getUsername())%></td>
                                <td style="white-space: nowrap;">
                                    <%= intern.getInternshipStart()%> <br>
                                    <small>to <%= intern.getInternshipEnd()%></small>
                                </td>
                                <td><span class="status-badge">Archived</span></td>
                                <td class="action-cell">
                                    <a href="SupervisorInternManagementServlet?action=viewHistory&userId=<%= intern.getUserId()%>"
                                       class="btn-action btn-primary" title="View Attendance History">
                                        <i class="fa-solid fa-history"></i> History
                                    </a>
                                    <button type="button" class="btn-action btn-primary" title="Export PDF report"
                                            data-id="<%= intern.getUserId()%>"
                                            data-name="<%= esc(intern.getFullName())%>"
                                            onclick="openExport(this.dataset.id, this.dataset.name, '', '')">
                                        <i class="fa-solid fa-file-pdf"></i> Export
                                    </button>
                                    <a href="SupervisorInternManagementServlet?action=unarchive&userId=<%= intern.getUserId()%>"
                                       class="btn-action btn-outline"
                                       onclick="return confirm('Restore this intern account? They will be able to log in again.');">
                                        <i class="fa-solid fa-box-open"></i> Restore
                                    </a>
                                </td>
                            </tr>
                            <%  }
                            } else { %>
                            <tr>
                                <td colspan="5" style="text-align: center; color: #6c757d; padding: 20px;">
                                    No archived interns yet.
                                </td>
                            </tr>
                            <% } %>

                            <tr id="noResultsRow" style="display: none;">
                                <td colspan="5" style="text-align: center; color: #6c757d; padding: 20px;">
                                    No matching interns found.
                                </td>
                            </tr>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>

        <script>
            function filterTable() {
                const f = document.getElementById("searchName").value.toLowerCase().trim();
                const rows = document.querySelectorAll("#internsTable tbody .intern-row");
                let visible = 0;
                rows.forEach(row => {
                    const ok = row.cells[0].textContent.toLowerCase().includes(f)
                            || row.cells[1].textContent.toLowerCase().includes(f);
                    row.style.display = ok ? "" : "none";
                    if (ok) visible++;
                });
                const none = document.getElementById("noResultsRow");
                if (none) none.style.display = (visible === 0 && rows.length > 0) ? "" : "none";
            }

            function resetFilters() {
                document.getElementById("searchName").value = "";
                filterTable();
            }
        </script>

        <script>
            // Show "Showing X of Y" next to the filters (runs after every filter change)
            (function () {
                var baseFilter = filterTable;
                filterTable = function () {
                    baseFilter();
                    var rows = document.querySelectorAll("#internsTable tbody .intern-row");
                    var visible = 0;
                    rows.forEach(function (r) { if (r.style.display !== "none") visible++; });
                    var out = document.getElementById("resultCount");
                    if (out) out.textContent = rows.length ? "Showing " + visible + " of " + rows.length : "";
                };
                filterTable();
            })();
        </script>

        <%@ include file="includes/exportDialog.jspf" %>
    </body>
</html>
