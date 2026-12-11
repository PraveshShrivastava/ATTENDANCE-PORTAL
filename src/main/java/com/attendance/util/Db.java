package com.attendance.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Opens JDBC connections using the db.* settings. */
public final class Db {

    private static final String URL = AppConfig.get("db.url", "jdbc:sqlite:${app.home}/attendance.db");

    static {
        try {
            Class.forName(AppConfig.get("db.driver", "org.sqlite.JDBC"));
            if (isSqlite()) {
                // Make sure the folder for the .db file exists
                java.nio.file.Path file = java.nio.file.Paths.get(URL.substring("jdbc:sqlite:".length()));
                if (file.getParent() != null) {
                    java.nio.file.Files.createDirectories(file.getParent());
                }
                System.out.println("[Attendance Portal] SQLite database: " + file.toAbsolutePath());
            }
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError("JDBC driver not found: " + e.getMessage());
        } catch (java.io.IOException e) {
            throw new ExceptionInInitializerError("Cannot create database folder: " + e.getMessage());
        }
    }

    private Db() { }

    public static boolean isSqlite() {
        return URL.startsWith("jdbc:sqlite");
    }

    public static Connection get() throws SQLException {
        Connection c = DriverManager.getConnection(URL,
                AppConfig.get("db.user", ""), AppConfig.get("db.password", ""));
        if (isSqlite()) {
            try (Statement s = c.createStatement()) {
                s.execute("PRAGMA foreign_keys = ON");
                s.execute("PRAGMA busy_timeout = 5000");
            }
        }
        return c;
    }
}
