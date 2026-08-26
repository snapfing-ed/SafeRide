import "package:firebase_messaging/firebase_messaging.dart";
import "package:flutter/foundation.dart";
import "package:flutter/material.dart";
import "../../core/network/api_client.dart";
import "../../core/routing/role_router.dart";
import "../../core/storage/token_storage.dart";
import "../models/auth_response.dart";

/// Handles a push message while the app is fully backgrounded/terminated.
/// MUST be a top-level function, annotated @pragma so the Flutter tool
/// keeps it reachable after tree-shaking -- this runs in a separate
/// isolate spun up by the OS, with no access to any state built up in
/// main(). Deliberately minimal: FCM auto-displays the system
/// notification from the "notification" block the backend sends (see
/// PushNotificationService on the backend); there is no UI to update in
/// a backgrounded isolate, and StompService delivers the same event over
/// the socket once the app is foregrounded again.
@pragma("vm:entry-point")
Future<void> firebaseMessagingBackgroundHandler(RemoteMessage message) async {
  debugPrint("Background push received: ${message.data}");
}

/// Singleton wrapper around Firebase Messaging: permission request, token
/// registration with the backend, and foreground/background/terminated
/// message handling. Uses a GlobalKey<NavigatorState> rather than
/// threading BuildContext through, since a push tap can arrive before any
/// screen exists (cold start) -- mirrors why StompService is a singleton
/// rather than screen-owned.
class PushNotificationService {
  PushNotificationService._();
  static final PushNotificationService instance = PushNotificationService._();

  final FirebaseMessaging _messaging = FirebaseMessaging.instance;
  final ApiClient _apiClient = ApiClient();

  GlobalKey<NavigatorState>? _navigatorKey;

  /// Call once from main(), after Firebase.initializeApp(). Safe to call
  /// registerCurrentToken() again after login -- the backend endpoint
  /// just overwrites the stored token (see UserService.updateFcmToken).
  Future<void> initialize(GlobalKey<NavigatorState> navigatorKey) async {
    _navigatorKey = navigatorKey;

    FirebaseMessaging.onBackgroundMessage(firebaseMessagingBackgroundHandler);

    final settings = await _messaging.requestPermission(
      alert: true,
      badge: true,
      sound: true,
    );
    debugPrint("Push permission status: ${settings.authorizationStatus}");

    _messaging.onTokenRefresh.listen((newToken) {
      debugPrint("FCM token refreshed");
      _registerToken(newToken);
    });

    // Foreground: StompService already delivers the same event live while
    // the app is open (WebSocket), so we deliberately do NOT show a
    // duplicate notification here -- just log. Revisit if an in-app toast
    // is wanted later.
    FirebaseMessaging.onMessage.listen((message) {
      debugPrint("Foreground push received: ${message.data}");
    });

    // App was backgrounded (not terminated) and the user tapped the
    // system notification.
    FirebaseMessaging.onMessageOpenedApp.listen(_handleTap);

    // App was fully terminated and launched by tapping the notification.
    final initialMessage = await _messaging.getInitialMessage();
    if (initialMessage != null) {
      _handleTap(initialMessage);
    }
  }

  /// Fetches the current device token and registers it with the backend.
  /// Call after a successful login/register -- the token isn't
  /// meaningful server-side until it's tied to a known user.
  Future<void> registerCurrentToken() async {
    final token = await _messaging.getToken();
    if (token != null) {
      await _registerToken(token);
    }
  }

  Future<void> _registerToken(String token) async {
    try {
      await _apiClient.dio.put(
        "/users/me/fcm-token",
        data: {"fcmToken": token},
      );
      debugPrint("FCM token registered with backend");
    } catch (e) {
      // Non-fatal, same best-effort philosophy as the backend sender --
      // a failed registration just means this device won't receive
      // pushes until the next successful call (e.g. next login).
      debugPrint("FCM token registration failed: $e");
    }
  }

  /// Routes to the role-appropriate home screen. Deliberately not a deep
  /// link to a specific ride yet -- the dashboard/active-ride screens
  /// already subscribe to STOMP for live state once opened, so landing
  /// there and letting the existing bell/active-ride UI take over is
  /// enough for Day 1.
  Future<void> _handleTap(RemoteMessage message) async {
    debugPrint("Push tapped: ${message.data}");
    final navigator = _navigatorKey?.currentState;
    if (navigator == null) return;

    final userJson = await TokenStorage.instance.getUserInfo();
    if (userJson == null) return;
    final user = UserInfo.fromJson(userJson);

    navigator.pushAndRemoveUntil(
      MaterialPageRoute(builder: (_) => RoleRouter.homeFor(user)),
      (route) => false,
    );
  }
}
