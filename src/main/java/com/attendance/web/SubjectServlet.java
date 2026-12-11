package com.attendance.web;

import com.attendance.dao.SubjectDao;
import com.attendance.model.Subject;

import java.util.stream.Collectors;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * GET  /api/subjects
 * POST /api/subjects action=save   code, name, iaMax
 * POST /api/subjects action=delete code
 */
public class SubjectServlet extends ApiServlet {

    private final SubjectDao dao = new SubjectDao();

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        ok(resp, dao.findAll().stream().map(Subject::toMap).collect(Collectors.toList()));
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = required(req, "action");
        if ("save".equals(action)) {
            String code = required(req, "code").toUpperCase();
            if (!code.matches("[A-Z0-9_-]{2,20}")) {
                throw new IllegalArgumentException("Subject code: 2-20 letters/digits, e.g. 22CS543");
            }
            int iaMax = intParam(req, "iaMax", 50);
            if (iaMax < 1 || iaMax > 100) {
                throw new IllegalArgumentException("IA maximum must be between 1 and 100");
            }
            dao.save(new Subject(code, required(req, "name"), iaMax));
            message(resp, "Subject " + code + " saved");
        } else if ("delete".equals(action)) {
            String code = required(req, "code");
            if (!dao.delete(code)) {
                throw new IllegalArgumentException("No subject " + code);
            }
            message(resp, "Subject " + code + " deleted with its attendance and marks");
        } else {
            throw new IllegalArgumentException("Unknown action: " + action);
        }
    }
}
