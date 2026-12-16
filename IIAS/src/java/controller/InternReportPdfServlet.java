package controller;

import dao.AttendanceDAO;
import dao.UserDAO;
import java.io.IOException;
import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import model.Attendance;
import model.User;
import util.InternMatrixPdf;
import util.InternReportPdf;

/**
 * Downloads one intern's attendance report as a PDF (supervisors only).
 *
 * GET InternReportPdfServlet?userId=12[&startDate=2026-01-01][&endDate=2026-03-31][&type=matrix]
 *
 *   (no type)    summary report: totals, pie chart and the daily table
 *   type=matrix  landscape matrix: one row per month, one column per day
 *
 * Without dates the report covers the whole internship up to today.
 * Registered with @WebServlet, so web.xml does not need to change.
 */
@WebServlet("/InternReportPdfServlet")
public class InternReportPdfServlet extends HttpServlet {

    private static final ZoneId MALAYSIA = ZoneId.of("Asia/Kuala_Lumpur");

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        User user = (session != null) ? (User) session.getAttribute("user") : null;
        if (user == null || !"supervisor".equalsIgnoreCase(user.getRole())) {
            response.sendRedirect("login.jsp");
            return;
        }

        try {
            int userId = Integer.parseInt(request.getParameter("userId"));
            User intern = new UserDAO().getUserById(userId);
            if (intern == null || !"intern".equalsIgnoreCase(intern.getRole())) {
                response.sendRedirect("SupervisorReportServlet?error=invalid");
                return;
            }

            LocalDate today = LocalDate.now(MALAYSIA);

            // default period: internship start -> internship end (or today if it is still running)
            LocalDate from = parseDate(request.getParameter("startDate"));
            if (from == null) {
                from = (intern.getInternshipStart() != null)
                        ? intern.getInternshipStart().toLocalDate() : today.minusDays(30);
            }
            LocalDate to = parseDate(request.getParameter("endDate"));
            if (to == null) {
                LocalDate end = (intern.getInternshipEnd() != null) ? intern.getInternshipEnd().toLocalDate() : null;
                to = (end != null && end.isBefore(today)) ? end : today;
            }
            if (to.isBefore(from)) { // dates picked the wrong way round
                LocalDate tmp = from;
                from = to;
                to = tmp;
            }

            List<Attendance> rows = new AttendanceDAO().getAttendanceRange(
                    userId, Date.valueOf(from), Date.valueOf(to));

            // type=matrix -> month x day matrix, anything else -> summary report with pie chart
            boolean matrix = "matrix".equalsIgnoreCase(request.getParameter("type"));
            LocalDateTime now = LocalDateTime.now(MALAYSIA);
            byte[] pdf = matrix
                    ? InternMatrixPdf.build(intern, from, to, rows, now)
                    : InternReportPdf.build(intern, from, to, rows, now);

            String safeName = String.valueOf(intern.getFullName()).replaceAll("[^A-Za-z0-9]+", "_")
                    .replaceAll("^_+|_+$", "");
            if (safeName.isEmpty()) {
                safeName = "intern_" + userId;
            }
            String fileName = (matrix ? "Attendance_Matrix_" : "Attendance_Report_") + safeName + "_" + from + "_to_" + to + ".pdf";

            response.setContentType("application/pdf");
            response.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");
            response.setHeader("Cache-Control", "no-store");
            response.setContentLength(pdf.length);
            response.getOutputStream().write(pdf);
            response.getOutputStream().flush();

        } catch (Exception e) {
            e.printStackTrace();
            if (!response.isCommitted()) {
                response.sendRedirect("SupervisorReportServlet?error=export_failed");
            }
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        doGet(request, response);
    }

    private static LocalDate parseDate(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (Exception e) {
            return null;
        }
    }
}
