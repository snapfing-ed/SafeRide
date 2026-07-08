package com.saferide.backend.notification.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final EmailService emailService;
    private final SmsService smsService;

    public void sendEmail(String to, String subject, String body) {
        emailService.send(to, subject, body);
    }

    public void sendSms(String phoneNumber, String message) {
        smsService.send(phoneNumber, message);
    }
}