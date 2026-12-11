package com.attendance.dao;

import com.attendance.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Log of every SMS the app has tried to send. */
public class NotificationDao {

    public static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public void insert(String rollNo, String phone, String subjectCode, String reason, String message,
                       String status, String provider, String response) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO notifications (roll_no, phone, subject_code, reason, message, status, provider, response, created_at) "
                             + "VALUES (?,?,?,?,?,?,?,?,?)")) {
            ps.setString(1, rollNo);
            ps.setString(2, phone);
            ps.setString(3, subjectCode);
            ps.setString(4, reason);
            ps.setString(5, message);
            ps.setString(6, status);
            ps.setString(7, provider);
            ps.setString(8, response == null ? null : response.substring(0, Math.min(500, response.length())));
            ps.setString(9, LocalDateTime.now().format(TS));
            ps.executeUpdate();
        }
    }

    /** True if this student already got a successful alert for this subject within the last {@code hours}. */
    public boolean recentlyNotified(String rollNo, String subjectCode, int hours) throws SQLException {
        String since = LocalDateTime.now().minusHours(hours).format(TS);
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT 1 FROM notifications WHERE roll_no=? AND subject_code=? AND status IN ('SENT','SIMULATED') AND created_at >= ?")) {
            ps.setString(1, rollNo);
            ps.setString(2, subjectCode);
            ps.setString(3, since);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public List<Map<String, Object>> recent(int limit) throws SQLException {
        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT n.*, s.name FROM notifications n LEFT JOIN students s ON s.roll_no = n.roll_no "
                             + "ORDER BY n.id DESC LIMIT ?")) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", rs.getInt("id"));
                    m.put("createdAt", rs.getString("created_at"));
                    m.put("rollNo", rs.getString("roll_no"));
                    m.put("name", rs.getString("name"));
                    m.put("phone", rs.getString("phone"));
                    m.put("subjectCode", rs.getString("subject_code"));
                    m.put("reason", rs.getString("reason"));
                    m.put("message", rs.getString("message"));
                    m.put("status", rs.getString("status"));
                    m.put("provider", rs.getString("provider"));
                    m.put("response", rs.getString("response"));
                    list.add(m);
                }
            }
        }
        return list;
    }

    public int countSent() throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM notifications WHERE status IN ('SENT','SIMULATED')");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
