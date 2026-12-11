package com.attendance.dao;

import com.attendance.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AttendanceDao {

    /** roll_no -> {attended, total} for one subject. */
    public Map<String, int[]> statsForSubject(String subjectCode) throws SQLException {
        String sql = "SELECT a.roll_no, COUNT(*) AS total, "
                + "SUM(CASE WHEN a.status = 'P' THEN 1 ELSE 0 END) AS attended "
                + "FROM attendance a JOIN class_sessions cs ON cs.id = a.session_id "
                + "WHERE cs.subject_code = ? GROUP BY a.roll_no";
        Map<String, int[]> stats = new HashMap<>();
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, subjectCode);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    stats.put(rs.getString("roll_no"), new int[]{rs.getInt("attended"), rs.getInt("total")});
                }
            }
        }
        return stats;
    }

    public boolean sessionExists(String subjectCode, String date, int period) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT 1 FROM class_sessions WHERE subject_code=? AND session_date=? AND period=?")) {
            ps.setString(1, subjectCode);
            ps.setString(2, date);
            ps.setInt(3, period);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Saves one class and every student's P/A mark in a single transaction. Returns the session id. */
    public int saveSession(String subjectCode, String date, int period, String takenBy,
                           Map<String, String> marks) throws SQLException {
        try (Connection c = Db.get()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO class_sessions (subject_code, session_date, period, taken_by) VALUES (?,?,?,?)")) {
                    ps.setString(1, subjectCode);
                    ps.setString(2, date);
                    ps.setInt(3, period);
                    ps.setString(4, takenBy);
                    ps.executeUpdate();
                }
                int sessionId;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT id FROM class_sessions WHERE subject_code=? AND session_date=? AND period=?")) {
                    ps.setString(1, subjectCode);
                    ps.setString(2, date);
                    ps.setInt(3, period);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        sessionId = rs.getInt(1);
                    }
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO attendance (session_id, roll_no, status) VALUES (?,?,?)")) {
                    for (Map.Entry<String, String> e : marks.entrySet()) {
                        ps.setInt(1, sessionId);
                        ps.setString(2, e.getKey());
                        ps.setString(3, e.getValue());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                c.commit();
                return sessionId;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /** All classes held for a subject, newest first, with present/absent counts. */
    public List<Map<String, Object>> listSessions(String subjectCode) throws SQLException {
        String sql = "SELECT cs.id, cs.session_date, cs.period, cs.taken_by, "
                + "SUM(CASE WHEN a.status='P' THEN 1 ELSE 0 END) AS present, "
                + "SUM(CASE WHEN a.status='A' THEN 1 ELSE 0 END) AS absent "
                + "FROM class_sessions cs LEFT JOIN attendance a ON a.session_id = cs.id "
                + "WHERE cs.subject_code = ? "
                + "GROUP BY cs.id, cs.session_date, cs.period, cs.taken_by "
                + "ORDER BY cs.session_date DESC, cs.period DESC";
        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, subjectCode);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", rs.getInt("id"));
                    m.put("date", rs.getString("session_date"));
                    m.put("period", rs.getInt("period"));
                    m.put("takenBy", rs.getString("taken_by"));
                    m.put("present", rs.getInt("present"));
                    m.put("absent", rs.getInt("absent"));
                    list.add(m);
                }
            }
        }
        return list;
    }

    /** Per-student marks for one class. */
    public List<Map<String, Object>> sessionDetail(int sessionId) throws SQLException {
        String sql = "SELECT a.roll_no, s.name, a.status FROM attendance a "
                + "JOIN students s ON s.roll_no = a.roll_no WHERE a.session_id = ? ORDER BY a.roll_no";
        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("rollNo", rs.getString(1));
                    m.put("name", rs.getString(2));
                    m.put("status", rs.getString(3));
                    list.add(m);
                }
            }
        }
        return list;
    }

    /** Flips one student's mark in an already saved class (P <-> A). */
    public boolean updateMark(int sessionId, String rollNo, String status) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("UPDATE attendance SET status=? WHERE session_id=? AND roll_no=?")) {
            ps.setString(1, status);
            ps.setInt(2, sessionId);
            ps.setString(3, rollNo);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean deleteSession(int sessionId) throws SQLException {
        try (Connection c = Db.get()) {
            c.setAutoCommit(false);
            try (PreparedStatement a = c.prepareStatement("DELETE FROM attendance WHERE session_id = ?");
                 PreparedStatement s = c.prepareStatement("DELETE FROM class_sessions WHERE id = ?")) {
                a.setInt(1, sessionId);
                a.executeUpdate();
                s.setInt(1, sessionId);
                boolean deleted = s.executeUpdate() > 0;
                c.commit();
                return deleted;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }
}
