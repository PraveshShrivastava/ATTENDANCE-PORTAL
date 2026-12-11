package com.attendance.web;

import com.attendance.util.Json;

import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * Base class for the JSON API servlets: turns exceptions into JSON errors
 * and offers small helpers for reading parameters.
 *   IllegalArgumentException -> 400, IllegalStateException -> 409, SQLException -> 500
 */
public abstract class ApiServlet extends HttpServlet {

    @FunctionalInterface
    protected interface Handler {
        void handle(HttpServletRequest req, HttpServletResponse resp) throws Exception;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        run(req, resp, this::get);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        run(req, resp, this::post);
    }

    protected void get(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        error(resp, 405, "GET not supported here");
    }

    protected void post(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        error(resp, 405, "POST not supported here");
    }

    private void run(HttpServletRequest req, HttpServletResponse resp, Handler h) throws IOException {
        req.setCharacterEncoding("UTF-8");
        try {
            h.handle(req, resp);
        } catch (IllegalArgumentException e) {
            error(resp, 400, e.getMessage());
        } catch (IllegalStateException e) {
            error(resp, 409, e.getMessage());
        } catch (SQLException e) {
            log("Database error", e);
            error(resp, 500, "Database error: " + e.getMessage());
        } catch (Exception e) {
            log("Unexpected error", e);
            error(resp, 500, "Server error: " + e.getMessage());
        }
    }

    // ---------- responses ----------

    protected static void json(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        resp.getWriter().write(Json.stringify(body));
    }

    protected static void ok(HttpServletResponse resp, Object body) throws IOException {
        json(resp, 200, body);
    }

    protected static void message(HttpServletResponse resp, String msg) throws IOException {
        ok(resp, map("ok", true, "message", msg));
    }

    protected static void error(HttpServletResponse resp, int status, String msg) throws IOException {
        if (!resp.isCommitted()) {
            resp.reset();
            json(resp, status, map("ok", false, "error", msg));
        }
    }

    /** map("a", 1, "b", 2) -> ordered Map */
    protected static Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            m.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return m;
    }

    // ---------- parameters ----------

    protected static String param(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        if (v == null) {
            return null;
        }
        v = v.trim();
        return v.isEmpty() ? null : v;
    }

    protected static String required(HttpServletRequest req, String name) {
        String v = param(req, name);
        if (v == null) {
            throw new IllegalArgumentException("Missing field: " + name);
        }
        return v;
    }

    protected static int intParam(HttpServletRequest req, String name, int def) {
        String v = param(req, name);
        if (v == null) {
            return def;
        }
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(name + " must be a whole number");
        }
    }

    protected static String currentUser(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        return s == null ? null : (String) s.getAttribute(AuthFilter.USER);
    }
}
