package com.attendance.dao;

import com.attendance.model.Student;
import com.attendance.model.Subject;
import com.attendance.util.AppConfig;
import com.attendance.util.Db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/** Creates the tables on first start and fills in sample data when the database is empty. */
public final class DatabaseInitializer {

    private DatabaseInitializer() { }

    public static void init() throws SQLException, IOException {
        if (Db.isSqlite()) {
            runScript("schema-sqlite.sql");
        }
        // For MySQL the tables come from schema-mysql.sql, run once by hand.
        if (new TeacherDao().count() == 0) {
            new TeacherDao().create(AppConfig.get("auth.default.user", "admin"), "Class Teacher",
                    AppConfig.get("auth.default.password", "admin123"));
        }
        if (new StudentDao().findAll().isEmpty()) {
            seedSampleData();
        }
    }

    private static void runScript(String resource) throws SQLException, IOException {
        String sql;
        try (InputStream in = DatabaseInitializer.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                throw new IOException(resource + " not found on classpath");
            }
            sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        try (Connection c = Db.get(); Statement st = c.createStatement()) {
            for (String stmt : sql.split(";")) {
                String trimmed = stmt.replaceAll("(?m)^\\s*--.*$", "").trim();
                if (!trimmed.isEmpty()) {
                    st.execute(trimmed);
                }
            }
        }
    }

    /**
     * Sample class: the original 5 students plus 5 more, 10 past classes of 22CS543
     * and IA marks, so every page has something to show on first run.
     * Phone numbers are placeholders - replace them before turning on a real SMS provider.
     */
    private static void seedSampleData() throws SQLException {
        SubjectDao subjects = new SubjectDao();
        subjects.save(new Subject("22CS543", "Advanced Java", 50));

        Object[][] rows = {
                // roll, name, attended out of 10, IA1, IA2
                {"CS01", "Aarav Sharma",   9, 42.0, 38.0},
                {"CS02", "Diya Patel",     6, 30.0, 28.0},
                {"CS03", "Rohan Verma",    8, 15.0, 18.0},
                {"CS04", "Sneha Kulkarni", 5, 22.0, 19.0},
                {"CS05", "Vikram Joshi",  10, 48.0, 45.0},
                {"CS06", "Ananya Rao",     9, 35.0, 40.0},
                {"CS07", "Karthik Nair",   7, 18.0, 21.0},
                {"CS08", "Meera Iyer",    10, 44.0, null},
                {"CS09", "Arjun Reddy",    8, 25.0, 27.0},
                {"CS10", "Priya Menon",    9, 33.0, 36.0},
        };

        StudentDao studentDao = new StudentDao();
        MarksDao marksDao = new MarksDao();
        for (int i = 0; i < rows.length; i++) {
            String roll = (String) rows[i][0];
            String phone = String.format("90000000%02d", i + 1);
            String parent = String.format("80000000%02d", i + 1);
            String email = ((String) rows[i][1]).split(" ")[0].toLowerCase() + "@example.edu";
            studentDao.save(new Student(roll, (String) rows[i][1], phone, parent, email, 5, "A"));
            marksDao.save(roll, "22CS543", (Double) rows[i][3], (Double) rows[i][4]);
        }

        // 10 past weekday classes. (j*7 + offset) % 10 runs through 0..9 once,
        // so a student with "attended = k" is present in exactly k classes.
        AttendanceDao attendanceDao = new AttendanceDao();
        LocalDate day = LocalDate.of(2026, 11, 9);
        for (int j = 0; j < 10; j++) {
            while (day.getDayOfWeek() == DayOfWeek.SATURDAY || day.getDayOfWeek() == DayOfWeek.SUNDAY) {
                day = day.plusDays(1);
            }
            Map<String, String> marks = new LinkedHashMap<>();
            for (int i = 0; i < rows.length; i++) {
                int attended = (Integer) rows[i][2];
                marks.put((String) rows[i][0], ((j * 7 + i * 3) % 10) < attended ? "P" : "A");
            }
            attendanceDao.saveSession("22CS543", day.toString(), 1, "admin", marks);
            day = day.plusDays(1);
        }
    }
}
