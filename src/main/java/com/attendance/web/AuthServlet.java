package com.attendance.web;

import com.attendance.dao.TeacherDao;
import com.attendance.service.EligibilityService;
import com.attendance.service.NotificationService;
import com.attendance.util.AppConfig;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * GET  /api/auth                      -> who is logged in + app settings
 * POST /api/auth action=login         username, password
 * POST /api/auth action=logout
 * POST /api/auth action=password      current, newPassword
 */
public class AuthServlet extends ApiServlet {

    private final TeacherDao teacherDao = new TeacherDao();

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String user = currentUser(req);
        HttpSession s = req.getSession(false);
        ok(resp, map(
                "loggedIn", user != null,
                "user", user,
                "name", s == null ? null : s.getAttribute(AuthFilter.USER_NAME),
                "college", AppConfig.get("college.name", "College"),
                "minAttendance", EligibilityService.minAttendance(),
                "minIaPercent", EligibilityService.minIaPercent(),
                "smsProvider", NotificationService.sender().name()));
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = required(req, "action");
        switch (action) {
            case "login": {
                String username = required(req, "username");
                String name = teacherDao.authenticate(username, required(req, "password"));
                if (name == null) {
                    error(resp, 401, "Wrong username or password");
                    return;
                }
                HttpSession old = req.getSession(false);
                if (old != null) {
                    old.invalidate();
                }
                HttpSession s = req.getSession(true);
                s.setAttribute(AuthFilter.USER, username);
                s.setAttribute(AuthFilter.USER_NAME, name);
                s.setMaxInactiveInterval(60 * 60 * 4);
                message(resp, "Welcome, " + name);
                break;
            }
            case "logout": {
                HttpSession s = req.getSession(false);
                if (s != null) {
                    s.invalidate();
                }
                message(resp, "Logged out");
                break;
            }
            case "password": {
                String user = currentUser(req);
                if (user == null) {
                    error(resp, 401, "Please log in");
                    return;
                }
                if (teacherDao.authenticate(user, required(req, "current")) == null) {
                    throw new IllegalArgumentException("Current password is wrong");
                }
                String next = required(req, "newPassword");
                if (next.length() < 6) {
                    throw new IllegalArgumentException("New password must be at least 6 characters");
                }
                teacherDao.changePassword(user, next);
                message(resp, "Password changed");
                break;
            }
            default:
                throw new IllegalArgumentException("Unknown action: " + action);
        }
    }
}
