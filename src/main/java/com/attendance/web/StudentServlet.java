package com.attendance.web;

import com.attendance.dao.StudentDao;
import com.attendance.model.Student;

import java.util.stream.Collectors;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * GET  /api/students
 * POST /api/students action=save   rollNo, name, phone, parentPhone, email, semester, section
 * POST /api/students action=delete rollNo
 */
public class StudentServlet extends ApiServlet {

    private final StudentDao dao = new StudentDao();

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        ok(resp, dao.findAll().stream().map(Student::toMap).collect(Collectors.toList()));
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = required(req, "action");
        if ("save".equals(action)) {
            String roll = required(req, "rollNo").toUpperCase();
            if (!roll.matches("[A-Z0-9_-]{1,20}")) {
                throw new IllegalArgumentException("Roll number: letters/digits only, up to 20 characters");
            }
            String phone = phone(req, "phone", "Student phone");
            String parent = phone(req, "parentPhone", "Parent phone");
            String email = param(req, "email");
            if (email != null && !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
                throw new IllegalArgumentException("Email looks wrong");
            }
            int sem = intParam(req, "semester", 5);
            if (sem < 1 || sem > 8) {
                throw new IllegalArgumentException("Semester must be 1-8");
            }
            String section = param(req, "section");
            dao.save(new Student(roll, required(req, "name"), phone, parent, email, sem,
                    section == null ? "A" : section.toUpperCase()));
            message(resp, "Student " + roll + " saved");
        } else if ("delete".equals(action)) {
            String roll = required(req, "rollNo");
            if (!dao.delete(roll)) {
                throw new IllegalArgumentException("No student " + roll);
            }
            message(resp, "Student " + roll + " deleted");
        } else {
            throw new IllegalArgumentException("Unknown action: " + action);
        }
    }

    /** Accepts 10-digit Indian numbers or +country numbers; spaces and dashes are ignored. */
    private static String phone(HttpServletRequest req, String name, String label) {
        String p = param(req, name);
        if (p == null) {
            return null;
        }
        String cleaned = p.replaceAll("[\\s-]", "");
        if (!cleaned.matches("\\+?\\d{10,15}")) {
            throw new IllegalArgumentException(label + " must be 10 digits (or +country code and number)");
        }
        return cleaned;
    }
}
