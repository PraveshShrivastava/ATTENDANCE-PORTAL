package com.attendance.dao;

import com.attendance.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;

/** IA1 / IA2 marks per student per subject. A null mark means "not entered yet". */
public class MarksDao {

    /** roll_no -> {ia1, ia2} for one subject. */
    public Map<String, Double[]> forSubject(String subjectCode) throws SQLException {
        Map<String, Double[]> marks = new HashMap<>();
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("SELECT roll_no, ia1, ia2 FROM marks WHERE subject_code = ?")) {
            ps.setString(1, subjectCode);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    marks.put(rs.getString(1), new Double[]{nullable(rs, 2), nullable(rs, 3)});
                }
            }
        }
        return marks;
    }

    public void save(String rollNo, String subjectCode, Double ia1, Double ia2) throws SQLException {
        try (Connection c = Db.get()) {
            int updated;
            try (PreparedStatement ps = c.prepareStatement("UPDATE marks SET ia1=?, ia2=? WHERE roll_no=? AND subject_code=?")) {
                setNullable(ps, 1, ia1);
                setNullable(ps, 2, ia2);
                ps.setString(3, rollNo);
                ps.setString(4, subjectCode);
                updated = ps.executeUpdate();
            }
            if (updated == 0) {
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO marks (roll_no, subject_code, ia1, ia2) VALUES (?,?,?,?)")) {
                    ps.setString(1, rollNo);
                    ps.setString(2, subjectCode);
                    setNullable(ps, 3, ia1);
                    setNullable(ps, 4, ia2);
                    ps.executeUpdate();
                }
            }
        }
    }

    private static Double nullable(ResultSet rs, int col) throws SQLException {
        double v = rs.getDouble(col);
        return rs.wasNull() ? null : v;
    }

    private static void setNullable(PreparedStatement ps, int idx, Double v) throws SQLException {
        if (v == null) {
            ps.setNull(idx, Types.DOUBLE);
        } else {
            ps.setDouble(idx, v);
        }
    }
}
