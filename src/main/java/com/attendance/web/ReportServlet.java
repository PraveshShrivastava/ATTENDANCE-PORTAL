package com.attendance.web;

import com.attendance.service.ReportService;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * GET  /api/reports?subject=CODE        -> download CSV (opens in Excel)
 * POST /api/reports subject=CODE        -> save a backup CSV on the server (background thread)
 */
public class ReportServlet extends ApiServlet {

    private final ReportService service = new ReportService();

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String subject = required(req, "subject");
        if (!subject.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("Bad subject code");
        }
        byte[] csv = service.csv(subject).getBytes(StandardCharsets.UTF_8);
        resp.setContentType("text/csv;charset=UTF-8");
        resp.setHeader("Content-Disposition",
                "attachment; filename=\"Report_" + subject + "_" + LocalDate.now() + ".csv\"");
        resp.getOutputStream().write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF}); // BOM so Excel reads UTF-8
        resp.getOutputStream().write(csv);
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String subject = required(req, "subject");
        if (!subject.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("Bad subject code");
        }
        Path file = service.saveBackupAsync(subject);
        message(resp, "Backup is being written on a background thread to " + file);
    }
}
