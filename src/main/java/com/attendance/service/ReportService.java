package com.attendance.service;

import com.attendance.model.StudentReport;
import com.attendance.util.AppConfig;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** CSV reports (open in Excel). Backups are written on a background thread. */
public class ReportService {

    private final EligibilityService eligibility = new EligibilityService();

    public String csv(String subjectCode) throws SQLException {
        List<StudentReport> reports = eligibility.reports(subjectCode);
        StringBuilder sb = new StringBuilder();
        sb.append("Roll No,Name,Phone,Parent Phone,Attended,Total,Attendance %,IA1,IA2,IA Average,Status,Reasons\n");
        for (StudentReport r : reports) {
            sb.append(cell(r.getStudent().getRollNo())).append(',')
              .append(cell(r.getStudent().getName())).append(',')
              .append(cell(r.getStudent().getPhone())).append(',')
              .append(cell(r.getStudent().getParentPhone())).append(',')
              .append(r.getAttended()).append(',')
              .append(r.getTotal()).append(',')
              .append(String.format("%.1f", r.getAttendancePercent())).append(',')
              .append(r.getIa1() == null ? "" : r.getIa1()).append(',')
              .append(r.getIa2() == null ? "" : r.getIa2()).append(',')
              .append(r.getIaAverage() == null ? "" : String.format("%.1f", r.getIaAverage())).append(',')
              .append(r.getStatus()).append(',')
              .append(cell(String.join("; ", r.getReasons()))).append('\n');
        }
        return sb.toString();
    }

    /** Writes reports/Report_<subject>_<date>.csv on a separate thread and returns the file path at once. */
    public Path saveBackupAsync(String subjectCode) throws SQLException {
        String content = csv(subjectCode);
        Path dir = Paths.get(AppConfig.get("reports.dir", "reports"));
        Path file = dir.resolve("Report_" + subjectCode + "_" + LocalDate.now() + ".csv");
        Thread backupThread = new Thread(() -> {
            try {
                Files.createDirectories(dir);
                try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                    w.write(content);
                }
                System.out.println("[Background Thread] Report saved: " + file.toAbsolutePath());
            } catch (IOException e) {
                System.err.println("[Background Thread] Could not save report: " + e.getMessage());
            }
        }, "report-backup");
        backupThread.start();
        return file.toAbsolutePath();
    }

    private static String cell(String s) {
        if (s == null) {
            return "";
        }
        // Stop spreadsheet formula injection and quote commas/quotes
        if (!s.isEmpty() && "=+-@".indexOf(s.charAt(0)) >= 0) {
            s = "'" + s;
        }
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
