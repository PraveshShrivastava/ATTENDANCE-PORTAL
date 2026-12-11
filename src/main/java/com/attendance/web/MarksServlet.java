package com.attendance.web;

import com.attendance.dao.MarksDao;
import com.attendance.dao.StudentDao;
import com.attendance.dao.SubjectDao;
import com.attendance.model.Student;
import com.attendance.model.StudentReport;
import com.attendance.model.Subject;
import com.attendance.service.EligibilityService;

import java.util.stream.Collectors;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * IA marks.
 * GET  /api/marks?subject=CODE  -> every student with IA1, IA2, average and status
 * POST /api/marks subject=CODE&ia1_CS01=40&ia2_CS01=35&...  (blank = not entered yet)
 */
public class MarksServlet extends ApiServlet {

    private final MarksDao marksDao = new MarksDao();
    private final StudentDao studentDao = new StudentDao();
    private final SubjectDao subjectDao = new SubjectDao();
    private final EligibilityService eligibility = new EligibilityService();

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        ok(resp, eligibility.reports(required(req, "subject")).stream()
                .map(StudentReport::toMap).collect(Collectors.toList()));
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        Subject subject = subjectDao.find(required(req, "subject"));
        if (subject == null) {
            throw new IllegalArgumentException("Unknown subject");
        }
        int saved = 0;
        // Validate everything first so a bad value does not leave half the class saved
        java.util.List<Object[]> rows = new java.util.ArrayList<>();
        for (Student s : studentDao.findAll()) {
            String r = s.getRollNo();
            if (req.getParameter("ia1_" + r) == null && req.getParameter("ia2_" + r) == null) {
                continue;
            }
            rows.add(new Object[]{r, mark(req, "ia1_" + r, subject, r, "IA1"), mark(req, "ia2_" + r, subject, r, "IA2")});
        }
        for (Object[] row : rows) {
            marksDao.save((String) row[0], subject.getCode(), (Double) row[1], (Double) row[2]);
            saved++;
        }
        message(resp, "IA marks saved for " + saved + " students");
    }

    private static Double mark(HttpServletRequest req, String name, Subject subject, String roll, String label) {
        String v = param(req, name);
        if (v == null) {
            return null;
        }
        double d;
        try {
            d = Double.parseDouble(v);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(roll + " " + label + ": '" + v + "' is not a number");
        }
        if (d < 0 || d > subject.getIaMax()) {
            throw new IllegalArgumentException(roll + " " + label + " must be between 0 and " + subject.getIaMax());
        }
        return d;
    }
}
