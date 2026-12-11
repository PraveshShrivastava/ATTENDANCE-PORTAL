package com.attendance.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One student's standing in one subject: attendance, IA marks and SEE eligibility.
 * Built by EligibilityService.
 */
public class StudentReport {

    public enum Status { ELIGIBLE, PENDING_MARKS, NOT_ELIGIBLE }

    private final Student student;
    private final Subject subject;
    private final int attended;
    private final int total;
    private final Double ia1;
    private final Double ia2;
    private final double minAttendance;
    private final double minIaPercent;

    public StudentReport(Student student, Subject subject, int attended, int total,
                         Double ia1, Double ia2, double minAttendance, double minIaPercent) {
        this.student = student;
        this.subject = subject;
        this.attended = attended;
        this.total = total;
        this.ia1 = ia1;
        this.ia2 = ia2;
        this.minAttendance = minAttendance;
        this.minIaPercent = minIaPercent;
    }

    public Student getStudent() { return student; }
    public int getAttended() { return attended; }
    public int getTotal() { return total; }
    public Double getIa1() { return ia1; }
    public Double getIa2() { return ia2; }

    /** Attendance %; 100 when no classes have been held yet. */
    public double getAttendancePercent() {
        return total == 0 ? 100.0 : attended * 100.0 / total;
    }

    /** Average of the IA marks that have been entered, or null if none. */
    public Double getIaAverage() {
        if (ia1 == null && ia2 == null) {
            return null;
        }
        if (ia1 == null) {
            return ia2;
        }
        if (ia2 == null) {
            return ia1;
        }
        return (ia1 + ia2) / 2.0;
    }

    public double getMinIaMarks() {
        return subject.getIaMax() * minIaPercent / 100.0;
    }

    public boolean isAttendanceShort() {
        return getAttendancePercent() < minAttendance;
    }

    public boolean isMarksPending() {
        return ia1 == null || ia2 == null;
    }

    public boolean isIaShort() {
        return !isMarksPending() && getIaAverage() < getMinIaMarks();
    }

    public Status getStatus() {
        if (isAttendanceShort() || isIaShort()) {
            return Status.NOT_ELIGIBLE;
        }
        return isMarksPending() ? Status.PENDING_MARKS : Status.ELIGIBLE;
    }

    public List<String> getReasons() {
        List<String> reasons = new ArrayList<>();
        if (isAttendanceShort()) {
            reasons.add(String.format("Attendance %.1f%% (min %.0f%%)", getAttendancePercent(), minAttendance));
        }
        if (isIaShort()) {
            reasons.add(String.format("IA average %.1f/%d (min %.1f)", getIaAverage(), subject.getIaMax(), getMinIaMarks()));
        }
        return reasons;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>(student.toMap());
        m.put("subjectCode", subject.getCode());
        m.put("attended", attended);
        m.put("total", total);
        m.put("attendancePercent", getAttendancePercent());
        m.put("ia1", ia1);
        m.put("ia2", ia2);
        m.put("iaAverage", getIaAverage());
        m.put("iaMax", subject.getIaMax());
        m.put("minIaMarks", getMinIaMarks());
        m.put("attendanceShort", isAttendanceShort());
        m.put("iaShort", isIaShort());
        m.put("marksPending", isMarksPending());
        m.put("status", getStatus().name());
        m.put("reasons", getReasons());
        return m;
    }
}
