package com.attendance.web;

import com.attendance.dao.AttendanceDao;
import com.attendance.dao.NotificationDao;
import com.attendance.model.StudentReport;
import com.attendance.service.EligibilityService;

import java.util.List;
import java.util.OptionalDouble;
import java.util.stream.Collectors;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * GET /api/eligibility?subject=CODE
 * Everything the Dashboard and Eligibility pages need: per-student reports, defaulters,
 * not-eligible list and summary numbers.
 */
public class EligibilityServlet extends ApiServlet {

    private final EligibilityService service = new EligibilityService();
    private final AttendanceDao attendanceDao = new AttendanceDao();
    private final NotificationDao notificationDao = new NotificationDao();

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String subject = required(req, "subject");
        List<StudentReport> reports = service.reports(subject);

        List<Object> all = reports.stream().map(StudentReport::toMap).collect(Collectors.toList());
        List<Object> defaulters = reports.stream()
                .filter(StudentReport::isAttendanceShort)
                .map(StudentReport::toMap).collect(Collectors.toList());
        List<Object> notEligible = reports.stream()
                .filter(r -> r.getStatus() == StudentReport.Status.NOT_ELIGIBLE)
                .map(StudentReport::toMap).collect(Collectors.toList());
        long pending = reports.stream().filter(r -> r.getStatus() == StudentReport.Status.PENDING_MARKS).count();
        long eligible = reports.stream().filter(r -> r.getStatus() == StudentReport.Status.ELIGIBLE).count();
        OptionalDouble avg = reports.stream().filter(r -> r.getTotal() > 0)
                .mapToDouble(StudentReport::getAttendancePercent).average();

        ok(resp, map(
                "summary", map(
                        "students", reports.size(),
                        "classesHeld", attendanceDao.listSessions(subject).size(),
                        "averageAttendance", avg.isPresent() ? avg.getAsDouble() : null,
                        "defaulters", defaulters.size(),
                        "notEligible", notEligible.size(),
                        "eligible", eligible,
                        "pendingMarks", pending,
                        "smsSent", notificationDao.countSent()),
                "rules", map(
                        "minAttendance", EligibilityService.minAttendance(),
                        "minIaPercent", EligibilityService.minIaPercent()),
                "reports", all,
                "defaulters", defaulters,
                "notEligible", notEligible));
    }
}
