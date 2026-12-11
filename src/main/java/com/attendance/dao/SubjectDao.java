package com.attendance.dao;

import com.attendance.model.Subject;
import com.attendance.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SubjectDao {

    public List<Subject> findAll() throws SQLException {
        List<Subject> list = new ArrayList<>();
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("SELECT code, name, ia_max FROM subjects ORDER BY code");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Subject(rs.getString(1), rs.getString(2), rs.getInt(3)));
            }
        }
        return list;
    }

    public Subject find(String code) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("SELECT code, name, ia_max FROM subjects WHERE code = ?")) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new Subject(rs.getString(1), rs.getString(2), rs.getInt(3)) : null;
            }
        }
    }

    public void save(Subject s) throws SQLException {
        try (Connection c = Db.get()) {
            int updated;
            try (PreparedStatement ps = c.prepareStatement("UPDATE subjects SET name=?, ia_max=? WHERE code=?")) {
                ps.setString(1, s.getName());
                ps.setInt(2, s.getIaMax());
                ps.setString(3, s.getCode());
                updated = ps.executeUpdate();
            }
            if (updated == 0) {
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO subjects (code, name, ia_max) VALUES (?,?,?)")) {
                    ps.setString(1, s.getCode());
                    ps.setString(2, s.getName());
                    ps.setInt(3, s.getIaMax());
                    ps.executeUpdate();
                }
            }
        }
    }

    public boolean delete(String code) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("DELETE FROM subjects WHERE code = ?")) {
            ps.setString(1, code);
            return ps.executeUpdate() > 0;
        }
    }
}
