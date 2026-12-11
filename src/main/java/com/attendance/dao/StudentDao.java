package com.attendance.dao;

import com.attendance.model.Student;
import com.attendance.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class StudentDao {

    private static final String COLS = "roll_no, name, phone, parent_phone, email, semester, section";

    public List<Student> findAll() throws SQLException {
        List<Student> list = new ArrayList<>();
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLS + " FROM students ORDER BY roll_no");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    public Student find(String rollNo) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLS + " FROM students WHERE roll_no = ?")) {
            ps.setString(1, rollNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /** Inserts a new student, or updates the existing one with the same roll number. */
    public void save(Student s) throws SQLException {
        try (Connection c = Db.get()) {
            int updated;
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE students SET name=?, phone=?, parent_phone=?, email=?, semester=?, section=? WHERE roll_no=?")) {
                ps.setString(1, s.getName());
                ps.setString(2, s.getPhone());
                ps.setString(3, s.getParentPhone());
                ps.setString(4, s.getEmail());
                ps.setInt(5, s.getSemester());
                ps.setString(6, s.getSection());
                ps.setString(7, s.getRollNo());
                updated = ps.executeUpdate();
            }
            if (updated == 0) {
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO students (" + COLS + ") VALUES (?,?,?,?,?,?,?)")) {
                    ps.setString(1, s.getRollNo());
                    ps.setString(2, s.getName());
                    ps.setString(3, s.getPhone());
                    ps.setString(4, s.getParentPhone());
                    ps.setString(5, s.getEmail());
                    ps.setInt(6, s.getSemester());
                    ps.setString(7, s.getSection());
                    ps.executeUpdate();
                }
            }
        }
    }

    public boolean delete(String rollNo) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("DELETE FROM students WHERE roll_no = ?")) {
            ps.setString(1, rollNo);
            return ps.executeUpdate() > 0;
        }
    }

    private Student map(ResultSet rs) throws SQLException {
        return new Student(rs.getString("roll_no"), rs.getString("name"), rs.getString("phone"),
                rs.getString("parent_phone"), rs.getString("email"), rs.getInt("semester"), rs.getString("section"));
    }
}
