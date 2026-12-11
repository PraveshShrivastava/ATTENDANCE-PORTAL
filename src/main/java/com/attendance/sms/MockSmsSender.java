package com.attendance.sms;

/** Default sender: sends nothing, just prints the message. Safe for demos and viva. */
public class MockSmsSender implements SmsSender {

    @Override
    public String name() {
        return "mock";
    }

    @Override
    public Result send(String phone, String message) {
        System.out.println("[SMS-MOCK] to " + phone + ": " + message);
        return new Result("SIMULATED", "Mock mode - no real SMS sent. Set sms.provider to send real messages.");
    }
}
