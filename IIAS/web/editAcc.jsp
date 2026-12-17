<%@page import="model.User"%>
<%
    User user = (User) session.getAttribute("user");

    if (user == null || !"intern".equals(user.getRole())) {
        response.sendRedirect("login.jsp");
        return;
    }
%>

<!DOCTYPE html>
<html>
    <head>
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <meta charset="UTF-8">
        <title>Edit Profile</title>
        <link rel="stylesheet" href="css/intern.css">
        <link rel="stylesheet" href="css/dashboard.css">
        <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.5.2/css/all.min.css">
    </head>
    <body>
        <div class="app">
            <header class="app-bar">
                <a href="dashboard.jsp" class="icon-btn" aria-label="Back to dashboard">
                    <i class="fa-solid fa-arrow-left"></i>
                </a>
                <div class="title">
                    <h1>Edit Account</h1>
                    <p class="sub">Update your profile details</p>
                </div>
            </header>

            <main class="app-body">
                <div class="card form-container">
                    <form action="EditProfileServlet" method="POST">

                        <div class="form-group">
                            <label for="username"><i class="fa-solid fa-at"></i> Username</label>
                            <input type="text" id="username" name="username" value="<%= user.getUsername()%>" required>
                        </div>

                        <div class="form-group">
                            <label for="fullName"><i class="fa-solid fa-user"></i> Full Name</label>
                            <input type="text" id="fullName" name="fullName" value="<%= user.getFullName()%>" required>
                        </div>

                        <div class="form-group">
                            <label for="password"><i class="fa-solid fa-lock"></i> New Password</label>
                            <input type="password" id="password" name="password" placeholder="Leave blank to keep current password">
                        </div>

                        <div class="form-row">
                            <div class="form-group">
                                <label for="startDate"><i class="fa-regular fa-calendar"></i> Internship Start Date</label>
                                <input type="date" id="startDate" name="startDate" value="<%= user.getInternshipStart() != null ? user.getInternshipStart() : ""%>" required>
                            </div>

                            <div class="form-group">
                                <label for="endDate"><i class="fa-regular fa-calendar-check"></i> Internship End Date</label>
                                <input type="date" id="endDate" name="endDate" value="<%= user.getInternshipEnd()!= null ? user.getInternshipEnd() : ""%>" required>
                            </div>
                        </div>

                        <div class="btn-container">
                            <button type="submit" class="save-btn">Save Changes</button>
                            <a href="dashboard.jsp" class="cancel-btn">Cancel</a>
                        </div>
                    </form>
                </div>
            </main>
        </div>
    </body>
</html>
