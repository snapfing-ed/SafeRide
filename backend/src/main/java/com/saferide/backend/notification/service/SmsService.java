package com.saferide.backend.notification.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class SmsService {

    // Stub for now — swap body for Twilio/Africa's Talking client later.
    public void send(String phoneNumber, String message) {
        log.info("[SMS STUB] To: {} | Message: {}", phoneNumber, message);
    }
}