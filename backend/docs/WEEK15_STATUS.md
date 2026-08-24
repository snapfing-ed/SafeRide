# Week 15 — Mobile Polish & Features

## Day 1: Push Notifications (FCM) — PAUSED, resume later
Backend: COMPLETE and verified.
Mobile setup: COMPLETE and verified.
Device delivery: BLOCKED — unresolved. See "Open issue" below.

- [x] Firebase Admin SDK (`com.google.firebase:firebase-admin:9.10.0`)
- [x] V16 migration: `users.fcm_token`
- [x] `FirebaseConfig`, `PushNotificationService` (backend)
- [x] `PUT /api/v1/users/me/fcm-token` endpoint — curl-verified
- [x] Push wired into RideService (request/accept/complete)
- [x] Mobile: firebase_core + firebase_messaging, google-services.json, Gradle plugin (v4.5.0)
- [x] `PushNotificationService` (mobile): permission request, token registration, foreground/background/terminated handlers, tap-to-navigate
- [x] Wired into auth_service.dart login()/register()
- [x] Real device token confirmed registered in Postgres (Infinix X665)
- [x] Ride request -> push call fires cleanly (no WARN) with real token, 3x confirmed
- [ ] OPEN ISSUE: push never displays on device with screen off. Doze
      whitelist confirmed (dumpsys deviceidle whitelist shows app listed),
      standby bucket confirmed EXEMPTED (bucket 5). Ruled out: Doze, battery
      optimization, app-level notification permission. Not yet tried: Firebase
      Console direct-send test (isolates device/Play Services from our
      backend/payload). Next session should start there.
- [ ] Wire push into AdminService verification results (approve/reject) — not started

## Known issues (backlog, unrelated to FCM)
- EmailService SMTP auth failing — pre-existing.
- @Async falling back to SimpleAsyncTaskExecutor (no primary/named TaskExecutor bean).
- background_location_service.dart appears to hold a stale JWT in its own
  HTTP client (separate from ApiClient's refresh interceptor) -- throws
  ExpiredJwtException repeatedly after ~15min in background. Bubbles to
  GlobalExceptionHandler as an unhandled 500 rather than clean 401.

## Day 2-5: Not started
