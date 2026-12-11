package com.attendance.service;

import com.attendance.dao.AttendanceDao;
import com.attendance.dao.StudentDao;
import com.attendance.dao.SubjectDao;
import com.attendance.model.Student;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public class AttendanceService {

    private final AttendanceDao attendanceDao = new AttendanceDao();
    private final StudentDao studentDao = new StudentDao();
    private final SubjectDao subjectDao = new SubjectDao();

    public AttendanceSession start(String subjectCode, String date, int period) throws SQLException {
        if (subjectDao.find(subjectCode) == null) {
            throw new IllegalArgumentException("Unknown subject: " + subjectCode);
        }
        try {
            LocalDate.parse(date);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Date must be YYYY-MM-DD");
        }
        if (period < 1 || period > 12) {
            throw new IllegalArgumentException("Period must be between 1 and 12");
        }
        if (attendanceDao.sessionExists(subjectCode, date, period)) {
            throw new IllegalStateException("Attendance for " + subjectCode + " on " + date + " (period " + period
                    + ") is already saved. Pick another period, or edit it from History.");
        }
        List<Student> students = studentDao.findAll();
        if (students.isEmpty()) {
            throw new IllegalStateException("Add students before taking attendance.");
        }
        return new AttendanceSession(subjectCode, date, period, students);
    }

    /** Writes the finished roll-call to the database. */
    public int finalizeSession(AttendanceSession session, String teacher) throws SQLException {
        if (!session.isComplete()) {
            throw new IllegalStateException("Mark every student before saving.");
        }
        return attendanceDao.saveSession(session.getSubjectCode(), session.getDate(), session.getPeriod(),
                teacher, session.getMarks());
    }
}
