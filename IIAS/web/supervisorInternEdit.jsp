<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="model.User" %>
<%@ page import="dao.UserDAO" %>

<%
    User user = (User) session.getAttribute("user");
    if (user == null || !"supervisor".equalsIgnoreCase(user.getRole())) {
        response.sendRedirect("login.jsp");
        return;
    }

    int userId = 0;
    User intern = null;
    
    try {
        String userIdParam = request.getParameter("userId");
        if (userIdParam != null && !userIdParam.isEmpty()) {
            userId = Integer.parseInt(userIdParam);
            UserDAO userDAO = new UserDAO();
            intern = userDAO.getUserById(userId);
        }
    } catch (Exception e) {
        e.printStackTrace();
    }

    if (intern == null) {
        response.sendRedirect("SupervisorInternManagementServlet");
        return;
    }

    request.setAttribute("activeMenu", "interns");
%>

<!DOCTYPE html>
<html lang="en">
    <head>
        <meta charset="UTF-8">
        <title>Supervisor - Edit Intern</title>
        <%@ include file="snippets/supervisor-head.jspf" %>
    </head>
    <body>

        <%@ include file="includes/sidebar.jspf" %>

        <!-- Main Content Wrapper -->
        <div class="main-content">
            <div class="container">
                
                <!-- Back Button & Header -->
                <div class="toolbar">
                    <a href="SupervisorInternManagementServlet" class="btn btn-outline">
                        <i class="fa-solid fa-arrow-left"></i> Back
                    </a>
                    <div class="header">
                        <h2><i class="fa-solid fa-pen-to-square"></i> Edit Intern Information</h2>
                    </div>
                </div>

                <!-- Edit Form -->
                <div class="form-card">
                    <form action="SupervisorInternManagementServlet?action=update" method="POST" class="form-grid">
                        <input type="hidden" name="userId" value="<%= intern.getUserId()%>">

                        <div class="form-group full">
                            <label for="fullName">Full Name</label>
                            <input type="text" id="fullName" name="fullName" value="<%= intern.getFullName()%>" placeholder="Enter intern's full name" required>
                        </div>

                        <div class="form-group">
                            <label for="username">Username</label>
                            <input type="text" id="username" name="username" value="<%= intern.getUsername()%>" placeholder="Enter username" required>
                        </div>

                        <div class="form-group">
                            <label for="password">Password</label>
                            <input type="password" id="password" name="password" placeholder="Leave blank to keep current password">
                            <span class="form-hint">Leave blank to keep current</span>
                        </div>

                        <div class="form-group">
                            <label for="startDate">Internship Start Date</label>
                            <input type="date" id="startDate" name="startDate" value="<%= intern.getInternshipStart()%>" required>
                        </div>

                        <div class="form-group">
                            <label for="endDate">Internship End Date</label>
                            <input type="date" id="endDate" name="endDate" value="<%= intern.getInternshipEnd()%>" required>
                        </div>

                        <div class="form-group">
                            <label for="leaveRemaining">Personal Leave Remaining</label>
                            <input type="number" id="leaveRemaining" name="leaveRemaining" value="<%= intern.getPersonalLeaveRemaining()%>" min="0" required>
                            <span class="form-hint">Days</span>
                        </div>

                        <div class="form-actions">
                            <button type="submit" class="btn btn-primary">
                                <i class="fa-solid fa-save"></i> Save Changes
                            </button>
                            <a href="SupervisorInternManagementServlet" class="btn btn-outline">
                                <i class="fa-solid fa-times"></i> Cancel
                            </a>
                        </div>
                    </form>
                </div>
            </div>
        </div>

    </body>
</html>
