<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="model.User"%>
<%
    User user = (User) session.getAttribute("user");

    if (user == null || !"supervisor".equals(user.getRole())) {
        response.sendRedirect("login.jsp");
        return;
    }
    request.setAttribute("activeMenu", "add");
%>

<!DOCTYPE html>
<html>
    <head>
        <meta charset="UTF-8">
        <title>Add Intern Account</title>
        <%@ include file="snippets/supervisor-head.jspf" %>
    </head>

    <body>

        <%@ include file="includes/sidebar.jspf" %>

        <div class="main-content">
            <div class="container">
                <h1 class="page-title">Add Intern Account</h1>

                <div class="form-card">
                    <form action="UserServlet" method="POST" class="form-grid">
                        <input type="hidden" name="action" value="add">

                        <div class="form-group full">
                            <label for="fullName">Full Name</label>
                            <input type="text" id="fullName" name="fullName" placeholder="Enter intern's official full name" required>
                        </div>

                        <div class="form-group">
                            <label for="username">Username</label>
                            <input type="text" id="username" name="username" placeholder="Create unique username" required>
                        </div>

                        <div class="form-group">
                            <label for="password">Password</label>
                            <input type="password" id="password" name="password" placeholder="Assign account password" required>
                        </div>

                        <div class="form-group">
                            <label for="startDate">Internship Start Date</label>
                            <input type="date" id="startDate" name="startDate" required>
                        </div>

                        <div class="form-group">
                            <label for="endDate">Internship End Date</label>
                            <input type="date" id="endDate" name="endDate" required>
                        </div>

                        <div class="form-actions">
                            <button type="submit" class="btn btn-primary">
                                <i class="fa-solid fa-user-plus"></i> Add User Account
                            </button>
                            <a href="SupervisorInternManagementServlet" class="btn btn-outline">Cancel</a>
                        </div>
                    </form>
                </div>
            </div>
        </div>

    </body>
</html>
