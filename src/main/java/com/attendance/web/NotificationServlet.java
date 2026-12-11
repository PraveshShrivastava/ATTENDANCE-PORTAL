package com.attendance.web;

import com.attendance.dao.NotificationDao;
import com.attendance.dao.SubjectDao;
import com.attendance.model.StudentReport;
import com.attendance.model.Subject;
import com.attendance.service.EligibilityService;
import com.attendance.service.NotificationService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * GET  /api/notifications?subject=CODE  -> SMS log + preview of the alert for each not-eligible student
 * POST /api/notifications subject=CODE&rollNos=CS02,CS04&force=false
 *      (no rollNos = every not-eligible student)
 */
public class NotificationServlet extends ApiServlet {

    private final NotificationDao dao = new NotificationDao();
    private final NotificationService service = new NotificationService();
    private final EligibilityService eligibility = new EligibilityService();
    private final SubjectDao subjectDao = new SubjectDao();

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        List<Object> preview = new ArrayList<>();
        String code = param(req, "subject");
        Subject subject = code == null ? null : subjectDao.find(code);
        if (subject != null) {
            for (StudentReport r : eligibility.notEligible(code)) {
                Map<String, Object> m = r.toMap();
                m.put("message", service.buildMessage(r, subject));
                preview.add(m);
            }
        }
        ok(resp, map(
                "provider", NotificationService.sender().name(),
                "preview", preview,
                "log", dao.recent(200)));
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String rolls = param(req, "rollNos");
        Set<String> rollNos = rolls == null ? new HashSet<>() : new HashSet<>(Arrays.asList(rolls.split("\\s*,\\s*")));
        boolean force = "true".equals(param(req, "force"));
        ok(resp, service.sendAlerts(required(req, "subject"), rollNos, force));
    }
}
