package com.attendance.sms;

/** Something that can deliver one text message. Pick the implementation with sms.provider. */
public interface SmsSender {

    /** Result of one send attempt. status is SENT, SIMULATED or FAILED. */
    final class Result {
        public final String status;
        public final String response;

        public Result(String status, String response) {
            this.status = status;
            this.response = response;
        }
    }

    String name();

    Result send(String phone, String message);

    static SmsSender fromConfig(String provider) {
        switch (provider == null ? "mock" : provider.trim().toLowerCase()) {
            case "fast2sms": return new Fast2SmsSender();
            case "twilio":   return new TwilioSmsSender();
            default:         return new MockSmsSender();
        }
    }
}
