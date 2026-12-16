/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/Servlet.java to edit this template
 */
package controller;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

import dao.AttendanceDAO;
import dao.GeofenceDAO;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Base64;
import model.Attendance;
import model.Geofence;
import model.User;
import util.ConfigManager;

import util.HaversineUtil;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalTime;
import java.time.ZoneId;
import dao.UserDAO;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

public class AttendanceServlet extends HttpServlet {

    private Cloudinary cloudinary;

    @Override
    public void init() throws ServletException {
        // Reads API credentials set in Render Environment Variables
        cloudinary = new Cloudinary(ObjectUtils.asMap(
                "cloud_name", System.getenv("CLOUDINARY_CLOUD_NAME"),
                "api_key", System.getenv("CLOUDINARY_API_KEY"),
                "api_secret", System.getenv("CLOUDINARY_API_SECRET")
        ));
    }

    //5.334279365266907, 103.14771422427407 plt
    //5.734034836476247, 102.49390592638133 ijt
    //5.4131091113581755, 103.0854658632978 oma
    //5.410929577902006, 103.08854473100098 ibh12
    //5.738359662486741, 102.50908217108032 hjt
    // Approved office locations {latitude, longitude}.
    // An intern can clock in/out from ANY of these.
    private static final double[][] OFFICE_LOCATIONS = {
        {5.734034836476247, 102.49390592638133}, // Office 1 (ijt)
        {5.335299888900009, 103.13952127236236} // Office 2
    };
    private static final int ALLOWED_RADIUS = 20;
    private static final String UPLOAD_DIR = "C:/Users/Win10/Desktop/WebDev/IIAS/uploads/selfies";

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        User user = (session != null) ? (User) session.getAttribute("user") : null;

        if (user == null) {
            response.sendRedirect("login.jsp");
            return;
        }

        String action = request.getParameter("action");
        AttendanceDAO attendanceDAO = new AttendanceDAO();

        if ("clockin".equals(action)) {
            handleClockIn(request, response, user, attendanceDAO);
        } else if ("clockout".equals(action)) {
            handleClockOut(request, response, user, attendanceDAO);
        }
    }

    private void handleClockIn(HttpServletRequest request, HttpServletResponse response, User user, AttendanceDAO attendanceDAO)
            throws IOException {

        double lat = parseCoordinate(request.getParameter("latitude"));
        double lon = parseCoordinate(request.getParameter("longitude"));

        //geofence exemption for onfield, and then check
        if (!refreshOnField(user) && isOutsideGeofence(lat, lon)) {
            response.sendRedirect("attendance.jsp?error=outsideGeofence");
            return;
        }

        // Determine Status
        // Use Malaysia time. LocalTime.now() uses the server's zone (UTC on most hosts), which
        // made the "late" check compare the wrong clock.
        LocalTime nowMalaysia = LocalTime.now(ZoneId.of("Asia/Kuala_Lumpur"));
        String attendanceStatus = nowMalaysia.isAfter(LocalTime.parse(ConfigManager.get("clock_in_time"))) ? "late" : "present";
        if (user.isOnField()) {
            attendanceStatus = "Out Station";
        }

        // Save Image
        String base64Image = request.getParameter("selfie");
        String selfiePathIn = saveSelfie(base64Image);

        String commentIn = request.getParameter("comment");

        boolean success = attendanceDAO.clockIn(user.getUserId(), attendanceStatus, selfiePathIn, commentIn);
        response.sendRedirect("attendance.jsp?success=" + (success ? "clockin" : "failed&error=clockinFailed"));
    }

    private void handleClockOut(HttpServletRequest request, HttpServletResponse response, User user, AttendanceDAO attendanceDAO)
            throws IOException {

        double lat = parseCoordinate(request.getParameter("latitude"));
        double lon = parseCoordinate(request.getParameter("longitude"));

        if (!refreshOnField(user) && isOutsideGeofence(lat, lon)) {
            response.sendRedirect("attendance.jsp?error=outsideGeofence");
            return;
        }

        // Save Image
        String base64Image = request.getParameter("selfie");
        String selfiePathOut = saveSelfie(base64Image);

        int attId = Integer.parseInt(request.getParameter("attID"));

        boolean success = attendanceDAO.clockOut(selfiePathOut, attId, user.getUserId());
        response.sendRedirect("attendance.jsp?success=" + (success ? "clockout" : "failed&error=clockoutFailed"));
    }

    // is_onfield is changed in the database (nightly event, and when an Out Station leave is
    // approved), so re-read it instead of trusting the copy cached in the session at login.
    private boolean refreshOnField(User user) {
        User fresh = new UserDAO().getUserById(user.getUserId());
        if (fresh != null) {
            user.setOnField(fresh.isOnField());
        }
        return user.isOnField();
    }

    // A missing / blank / garbled coordinate becomes NaN, which counts as "outside the geofence"
    // instead of crashing the request with a NumberFormatException.
    private double parseCoordinate(String value) {
        try {
            return Double.parseDouble(value);
        } catch (Exception e) {
            return Double.NaN;
        }
    }

    private boolean isOutsideGeofence(double lat, double lon) {
        // Inside the geofence if within the allowed radius of ANY office
        for (double[] office : OFFICE_LOCATIONS) {
            double distance = HaversineUtil.calculateDistance(lat, lon, office[0], office[1]);
            if (distance <= ALLOWED_RADIUS) {
                return false;
            }
        }
        return true;
    }

    private String saveSelfie(String base64Image) throws IOException {
        String imageUrl = null;
        if (base64Image != null && !base64Image.trim().isEmpty()) {

            // Pass the Base64 string directly to Cloudinary
            Map uploadResult = cloudinary.uploader().upload(base64Image, ObjectUtils.emptyMap());

            // Extract the secure HTTPS URL provided by Cloudinary
            imageUrl = (String) uploadResult.get("secure_url");

            // Save `imageUrl` into your Aiven database table (e.g. `selfie_path_in`)
            // dao.saveAttendanceSelfie(userId, imageUrl);
        }
        return imageUrl;
    }
}
