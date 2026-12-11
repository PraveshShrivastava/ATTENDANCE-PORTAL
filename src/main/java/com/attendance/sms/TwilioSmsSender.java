package com.attendance.sms;

import com.attendance.util.AppConfig;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

/** Twilio Messages API. Needs sms.twilio.sid, sms.twilio.token and sms.twilio.from. */
public class TwilioSmsSender implements SmsSender {

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    @Override
    public String name() {
        return "twilio";
    }

    @Override
    public Result send(String phone, String message) {
        String sid = AppConfig.get("sms.twilio.sid", "");
        String token = AppConfig.get("sms.twilio.token", "");
        String from = AppConfig.get("sms.twilio.from", "");
        if (sid.isEmpty() || token.isEmpty() || from.isEmpty()) {
            return new Result("FAILED", "sms.twilio.sid / token / from are not all set");
        }
        String to = toE164(phone);
        String form = "To=" + enc(to) + "&From=" + enc(from) + "&Body=" + enc(message);
        String auth = Base64.getEncoder().encodeToString((sid + ":" + token).getBytes(StandardCharsets.UTF_8));
        try {
            HttpRequest req = HttpRequest.newBuilder(
                            URI.create("https://api.twilio.com/2010-04-01/Accounts/" + enc(sid) + "/Messages.json"))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Basic " + auth)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form))
                    .build();
            HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
            boolean ok = resp.statusCode() == 201 || resp.statusCode() == 200;
            return new Result(ok ? "SENT" : "FAILED", "HTTP " + resp.statusCode() + " " + resp.body());
        } catch (Exception e) {
            return new Result("FAILED", e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    /** 9876543210 -> +919876543210 (uses sms.default.country.code). */
    static String toE164(String phone) {
        String trimmed = phone.trim();
        if (trimmed.startsWith("+")) {
            return "+" + trimmed.replaceAll("\\D", "");
        }
        String digits = trimmed.replaceAll("\\D", "");
        if (digits.length() == 10) {
            return "+" + AppConfig.get("sms.default.country.code", "91") + digits;
        }
        return "+" + digits;
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
