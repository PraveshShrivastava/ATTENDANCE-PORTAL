package com.attendance.sms;

import com.attendance.util.AppConfig;
import com.attendance.util.Json;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Fast2SMS (India) "Quick SMS" route. Needs sms.fast2sms.apikey.
 * Docs: https://docs.fast2sms.com
 */
public class Fast2SmsSender implements SmsSender {

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    @Override
    public String name() {
        return "fast2sms";
    }

    @Override
    public Result send(String phone, String message) {
        String apiKey = AppConfig.get("sms.fast2sms.apikey", "");
        if (apiKey.isEmpty()) {
            return new Result("FAILED", "sms.fast2sms.apikey is not set");
        }
        String digits = phone.replaceAll("\\D", "");
        String number = digits.length() > 10 ? digits.substring(digits.length() - 10) : digits;
        String body = "{\"route\":\"q\",\"language\":\"english\",\"flash\":0,"
                + "\"message\":" + Json.quote(message) + ",\"numbers\":" + Json.quote(number) + "}";
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create("https://www.fast2sms.com/dev/bulkV2"))
                    .timeout(Duration.ofSeconds(20))
                    .header("authorization", apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
            boolean ok = resp.statusCode() == 200 && resp.body().replace(" ", "").contains("\"return\":true");
            return new Result(ok ? "SENT" : "FAILED", "HTTP " + resp.statusCode() + " " + resp.body());
        } catch (Exception e) {
            return new Result("FAILED", e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
}
