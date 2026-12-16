package controller;

import dao.AttendanceDAO;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import model.User;

/**
 * Saves the comments an intern edited on viewRecord.jsp ("Save Comments").
 * That page posts to this servlet, but it did not exist, so saving always failed with a 404.
 *
 * Form fields: attendanceId (repeated, one per row) and comment_<attendanceId>.
 * Registered with @WebServlet (like SupervisorInternManagementServlet), so web.xml is unchanged.
 */
@WebServlet("/UpdateAttendanceCommentServlet")
public class UpdateAttendanceCommentServlet extends HttpServlet {

    private static final int MAX_COMMENT_LENGTH = 1000; // attendance.comm is varchar(1000)

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);
        User user = (session != null) ? (User) session.getAttribute("user") : null;
        if (user == null || !"intern".equalsIgnoreCase(user.getRole())) {
            response.sendRedirect("login.jsp");
            return;
        }

        Map<Integer, String> comments = new LinkedHashMap<>();
        String[] ids = request.getParameterValues("attendanceId");
        if (ids != null) {
            for (String rawId : ids) {
                try {
                    int id = Integer.parseInt(rawId.trim());
                    String comment = request.getParameter("comment_" + id);
                    if (comment == null) {
                        continue;
                    }
                    comment = comment.trim();
                    if (comment.length() > MAX_COMMENT_LENGTH) {
                        comment = comment.substring(0, MAX_COMMENT_LENGTH);
                    }
                    comments.put(id, comment.isEmpty() ? null : comment);
                } catch (NumberFormatException ignored) {
                    // skip a malformed id
                }
            }
        }

        // The DAO only updates rows that belong to the logged-in intern
        boolean ok = new AttendanceDAO().updateComments(user.getUserId(), comments);
        response.sendRedirect("AttendanceHistory?" + (ok ? "success=comments_saved" : "error=comments_failed"));
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.sendRedirect("AttendanceHistory");
    }
}
