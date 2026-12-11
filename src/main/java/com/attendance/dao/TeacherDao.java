package com.attendance.dao;

import com.attendance.util.Db;
import com.attendance.util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class TeacherDao {

    /** Returns the teacher's full name if the username/password are right, otherwise null. */
    public String authenticate(String username, String password) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("SELECT full_name, password_hash, salt FROM teachers WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && PasswordUtil.matches(password, rs.getString("salt"), rs.getString("password_hash"))) {
                    return rs.getString("full_name");
                }
            }
        }
        return null;
    }

    public void create(String username, String fullName, String password) throws SQLException {
        String salt = PasswordUtil.newSalt();
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("INSERT INTO teachers (username, full_name, password_hash, salt) VALUES (?,?,?,?)")) {
            ps.setString(1, username);
            ps.setString(2, fullName);
            ps.setString(3, PasswordUtil.hash(password, salt));
            ps.setString(4, salt);
            ps.executeUpdate();
        }
    }

    public void changePassword(String username, String newPassword) throws SQLException {
        String salt = PasswordUtil.newSalt();
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("UPDATE teachers SET password_hash=?, salt=? WHERE username=?")) {
            ps.setString(1, PasswordUtil.hash(newPassword, salt));
            ps.setString(2, salt);
            ps.setString(3, username);
            ps.executeUpdate();
        }
    }

    public int count() throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM teachers");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
