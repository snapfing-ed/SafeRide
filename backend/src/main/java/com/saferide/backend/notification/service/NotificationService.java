package com.saferide.backend.notification.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final EmailService emailService;
    private final SmsService smsService;
    private final PushNotificationService pushNotificationService;

    public void sendEmail(String to, String subject, String body) {
        emailService.send(to, subject, body);
    }

    public void sendSms(String phoneNumber, String message) {
        smsService.send(phoneNumber, message);
    }

    /**
     * Best-effort push -- see PushNotificationService javadoc. Safe to call
     * with a null/blank fcmToken (e.g. rider hasn't opened the app since
     * upgrading) -- it's a no-op, not an error.
     */
    public void sendPush(String fcmToken, String title, String body, Map<String, String> data) {
        pushNotificationService.send(fcmToken, title, body, data);
    }
}
