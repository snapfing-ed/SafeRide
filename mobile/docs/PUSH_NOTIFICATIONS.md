# Mobile — Push Notifications (FCM) Setup

## Day 1 — PAUSED, resume later (see backend/docs/WEEK15_STATUS.md for full context)

- [x] Firebase Android app registered under saferide-f2361 (same project as backend Admin SDK)
- [x] google-services.json placed in android/app/, committed (public client config, not a secret)
- [x] firebase_core + firebase_messaging added to pubspec.yaml
- [x] com.google.gms.google-services Gradle plugin wired (root + app build.gradle.kts) -- v4.5.0
- [x] PushNotificationService: permission request, token fetch/refresh/registration, foreground/background/terminated handlers, tap-to-navigate via GlobalKey navigatorKey
- [x] Wired into main.dart (Firebase.initializeApp before runApp)
- [x] Wired into auth_service.dart login()/register()
- [x] flutter pub get verified clean
- [x] Device build + install (Infinix X665, via build-and-install.ps1)
- [x] Real device token confirmed registered in Postgres (fcm_token column)
- [ ] OPEN ISSUE: push accepted by Firebase server-side (backend logs show
      no WARN on send) but never displays on device with screen off. Doze
      whitelist confirmed, standby bucket confirmed EXEMPTED (bucket 5),
      battery optimization disabled -- none of that was the cause. Not yet
      tried: Firebase Console direct-send test (Engage > Messaging > New
      campaign > Notifications, paste device FCM token from Postgres, send
      with screen off) to isolate device/Play Services from backend/payload.
      **Next session starts here.**
- [ ] Wire push into AdminService verification results (approve/reject)
