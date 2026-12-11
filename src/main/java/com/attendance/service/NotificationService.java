package com.attendance.service;

import com.attendance.dao.NotificationDao;
import com.attendance.dao.SubjectDao;
import com.attendance.model.Student;
import com.attendance.model.StudentReport;
import com.attendance.model.Subject;
import com.attendance.sms.SmsSender;
import com.attendance.util.AppConfig;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/**
 * Sends the "not eligible / low attendance" SMS to students (and parents).
 * Messages go out on a background thread pool so the page does not wait for the SMS gateway;
 * every attempt is written to the notifications table.
 */
public class NotificationService {

    private static final ExecutorService POOL = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "sms-sender");
        t.setDaemon(true);
        return t;
    });

    private final EligibilityService eligibility = new EligibilityService();
    private final NotificationDao notificationDao = new NotificationDao();
    private final SubjectDao subjectDao = new SubjectDao();

    public static SmsSender sender() {
        return SmsSender.fromConfig(AppConfig.get("sms.provider", "mock"));
    }

    public static void shutdown() {
        POOL.shutdown();
    }

    public String buildMessage(StudentReport r, Subject subject) {
        String college = AppConfig.get("college.name", "College");
        return "Dear " + r.getStudent().getName() + " (" + r.getStudent().getRollNo() + "), "
                + "you are currently not eligible for the SEE in " + subject.getName() + " (" + subject.getCode() + "): "
                + String.join(", ", r.getReasons())
                + ". Please meet your class teacher at the earliest. - " + college;
    }

    /**
     * Queues alerts for the given students (or every not-eligible student if rollNos is empty).
     * Returns a summary of what was queued and what was skipped.
     */
    public Map<String, Object> sendAlerts(String subjectCode, Set<String> rollNos, boolean force) throws SQLException {
        Subject subject = subjectDao.find(subjectCode);
        if (subject == null) {
            throw new IllegalArgumentException("Unknown subject: " + subjectCode);
        }
        List<StudentReport> targets = eligibility.notEligible(subjectCode).stream()
                .filter(r -> rollNos == null || rollNos.isEmpty() || rollNos.contains(r.getStudent().getRollNo()))
                .collect(Collectors.toList());

        int cooldown = AppConfig.getInt("sms.cooldown.hours", 24);
        boolean toParent = AppConfig.getBoolean("sms.notify.parent", true);
        SmsSender sender = sender();

        List<String> queued = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        for (StudentReport r : targets) {
            Student s = r.getStudent();
            if (!force && notificationDao.recentlyNotified(s.getRollNo(), subjectCode, cooldown)) {
                skipped.add(s.getRollNo() + " (already alerted in the last " + cooldown + "h)");
                continue;
            }
            List<String> phones = new ArrayList<>();
            if (isPhone(s.getPhone())) {
                phones.add(s.getPhone());
            }
            if (toParent && isPhone(s.getParentPhone())) {
                phones.add(s.getParentPhone());
            }
            if (phones.isEmpty()) {
                skipped.add(s.getRollNo() + " (no phone number)");
                continue;
            }
            String message = buildMessage(r, subject);
            String reason = String.join("; ", r.getReasons());
            for (String phone : phones) {
                POOL.submit(() -> deliver(sender, s.getRollNo(), phone, subjectCode, reason, message));
            }
            queued.add(s.getRollNo());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("provider", sender.name());
        result.put("queued", queued);
        result.put("skipped", skipped);
        return result;
    }

    private void deliver(SmsSender sender, String rollNo, String phone, String subjectCode, String reason, String message) {
        SmsSender.Result res = sender.send(phone, message);
        try {
            notificationDao.insert(rollNo, phone, subjectCode, reason, message, res.status, sender.name(), res.response);
        } catch (SQLException e) {
            System.err.println("Could not log SMS for " + rollNo + ": " + e.getMessage());
        }
    }

    public static boolean isPhone(String p) {
        return p != null && p.replaceAll("\\D", "").length() >= 10;
    }
}
