package com.saferide.backend.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;

/**
 * Initializes FirebaseApp from src/main/resources/firebase-service-account.json
 * (gitignored — never committed). If the file is missing, push notifications
 * are silently disabled rather than crashing the app — matches the "honesty
 * rule" in reverse: we don't fabricate a working push system if it isn't
 * configured, we just log and no-op.
 */
@Component
@Slf4j
public class FirebaseConfig {

    @PostConstruct
    public void init() {
        try (InputStream serviceAccount =
                     new ClassPathResource("firebase-service-account.json").getInputStream()) {

            if (FirebaseApp.getApps().isEmpty()) {
                FirebaseOptions options = FirebaseOptions.builder()
                        .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                        .build();
                FirebaseApp.initializeApp(options);
                log.info("Firebase initialized — push notifications enabled");
            }
        } catch (IOException e) {
            log.warn("firebase-service-account.json not found — push notifications disabled: {}",
                    e.getMessage());
        }
    }
}
