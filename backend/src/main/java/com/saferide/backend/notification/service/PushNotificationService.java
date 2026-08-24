package com.saferide.backend.notification.service;

import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Fire-and-forget push sends, mirroring EmailService's async pattern
 * (see AsyncConfig / Week 7 fix for why this must not block the caller).
 * A missing/invalid token or FirebaseApp not being initialized are both
 * logged and swallowed -- push is best-effort, never blocks a ride flow.
 */
@Service
@Slf4j
public class PushNotificationService {

    @Async
    public void send(String fcmToken, String title, String body, Map<String, String> data) {
        if (fcmToken == null || fcmToken.isBlank()) {
            return;
        }
        if (FirebaseApp.getApps().isEmpty()) {
            log.debug("Firebase not initialized — skipping push to {}", fcmToken);
            return;
        }
        try {
            Message.Builder builder = Message.builder()
                    .setToken(fcmToken)
                    .setNotification(Notification.builder()
                            .setTitle(title)
                            .setBody(body)
                            .build());
            if (data != null) {
                builder.putAllData(data);
            }
            FirebaseMessaging.getInstance().send(builder.build());
        } catch (FirebaseMessagingException e) {
            log.warn("Push send failed for token {}: {}", fcmToken, e.getMessage());
        }
    }
}
