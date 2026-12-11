package com.attendance.web;

import com.attendance.dao.AttendanceDao;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * GET  /api/history?subject=CODE        -> classes held
 * GET  /api/history?id=N                -> marks for one class
 * POST /api/history action=set          id, rollNo, status (P/A)  - correct a saved mark
 * POST /api/history action=delete       id
 */
public class HistoryServlet extends ApiServlet {

    private final AttendanceDao dao = new AttendanceDao();

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        if (param(req, "id") != null) {
            ok(resp, dao.sessionDetail(intParam(req, "id", 0)));
        } else {
            ok(resp, dao.listSessions(required(req, "subject")));
        }
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = required(req, "action");
        int id = intParam(req, "id", 0);
        if ("set".equals(action)) {
            String status = required(req, "status").toUpperCase();
            if (!status.equals("P") && !status.equals("A")) {
                throw new IllegalArgumentException("Status must be P or A");
            }
            if (!dao.updateMark(id, required(req, "rollNo"), status)) {
                throw new IllegalArgumentException("Record not found");
            }
            message(resp, "Updated");
        } else if ("delete".equals(action)) {
            if (!dao.deleteSession(id)) {
                throw new IllegalArgumentException("Class not found");
            }
            message(resp, "Class deleted");
        } else {
            throw new IllegalArgumentException("Unknown action: " + action);
        }
    }
}
