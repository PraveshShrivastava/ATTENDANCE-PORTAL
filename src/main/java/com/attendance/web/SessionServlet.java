package com.attendance.web;

import com.attendance.service.AttendanceService;
import com.attendance.service.AttendanceSession;

import java.time.LocalDate;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * Live roll-call (kept in the teacher's HTTP session until saved).
 * GET  /api/session                          -> current state
 * POST /api/session action=start             subject, date, period
 * POST /api/session action=present|absent|undo|allPresent|allAbsent|save|cancel
 */
public class SessionServlet extends ApiServlet {

    private static final String KEY = "attendanceSession";
    private final AttendanceService service = new AttendanceService();

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        AttendanceSession s = (AttendanceSession) req.getSession().getAttribute(KEY);
        ok(resp, s == null ? map("active", false) : s.toMap());
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        HttpSession http = req.getSession();
        String action = required(req, "action");
        AttendanceSession s = (AttendanceSession) http.getAttribute(KEY);

        if ("start".equals(action)) {
            if (s != null) {
                throw new IllegalStateException("A roll-call is already open. Save or cancel it first.");
            }
            String date = param(req, "date");
            s = service.start(required(req, "subject"), date == null ? LocalDate.now().toString() : date,
                    intParam(req, "period", 1));
            http.setAttribute(KEY, s);
            ok(resp, s.toMap());
            return;
        }
        if (s == null) {
            throw new IllegalStateException("No roll-call is open. Start one first.");
        }
        switch (action) {
            case "present":    s.markNext(true); break;
            case "absent":     s.markNext(false); break;
            case "allPresent": s.markAllRemaining(true); break;
            case "allAbsent":  s.markAllRemaining(false); break;
            case "undo":
                if (!s.undo()) {
                    throw new IllegalStateException("Nothing to undo");
                }
                break;
            case "cancel":
                http.removeAttribute(KEY);
                ok(resp, map("active", false, "message", "Roll-call cancelled - nothing was saved"));
                return;
            case "save": {
                int id = service.finalizeSession(s, currentUser(req));
                http.removeAttribute(KEY);
                ok(resp, map("active", false, "savedSessionId", id,
                        "message", "Attendance saved for " + s.getSubjectCode() + " on " + s.getDate()));
                return;
            }
            default:
                throw new IllegalArgumentException("Unknown action: " + action);
        }
        ok(resp, s.toMap());
    }
}
