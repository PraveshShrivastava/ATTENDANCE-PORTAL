package com.attendance.service;

import com.attendance.dao.AttendanceDao;
import com.attendance.dao.MarksDao;
import com.attendance.dao.StudentDao;
import com.attendance.dao.SubjectDao;
import com.attendance.model.StudentReport;
import com.attendance.model.Subject;
import com.attendance.util.AppConfig;

import java.sql.SQLException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Combines attendance and IA marks into one report per student (Stream API),
 * and decides who is a defaulter and who is not eligible for SEE.
 */
public class EligibilityService {

    private final StudentDao studentDao = new StudentDao();
    private final SubjectDao subjectDao = new SubjectDao();
    private final AttendanceDao attendanceDao = new AttendanceDao();
    private final MarksDao marksDao = new MarksDao();

    public static double minAttendance() {
        return AppConfig.getDouble("rules.attendance.min.percent", 75);
    }

    public static double minIaPercent() {
        return AppConfig.getDouble("rules.ia.min.percent", 40);
    }

    public List<StudentReport> reports(String subjectCode) throws SQLException {
        Subject subject = subjectDao.find(subjectCode);
        if (subject == null) {
            return Collections.emptyList();
        }
        Map<String, int[]> stats = attendanceDao.statsForSubject(subjectCode);
        Map<String, Double[]> marks = marksDao.forSubject(subjectCode);
        double minAtt = minAttendance();
        double minIa = minIaPercent();

        return studentDao.findAll().stream()
                .map(s -> {
                    int[] st = stats.getOrDefault(s.getRollNo(), new int[]{0, 0});
                    Double[] mk = marks.getOrDefault(s.getRollNo(), new Double[]{null, null});
                    return new StudentReport(s, subject, st[0], st[1], mk[0], mk[1], minAtt, minIa);
                })
                .collect(Collectors.toList());
    }

    /** Students below the attendance limit. */
    public List<StudentReport> defaulters(String subjectCode) throws SQLException {
        return reports(subjectCode).stream()
                .filter(StudentReport::isAttendanceShort)
                .collect(Collectors.toList());
    }

    /** Students who cannot sit for SEE (low attendance and/or low IA average). */
    public List<StudentReport> notEligible(String subjectCode) throws SQLException {
        return reports(subjectCode).stream()
                .filter(r -> r.getStatus() == StudentReport.Status.NOT_ELIGIBLE)
                .collect(Collectors.toList());
    }
}
