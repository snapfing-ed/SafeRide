class ApiConstants {
  // Defaults to localhost, which works for physical devices via
  // `adb reverse tcp:8080 tcp:8080`. Override for other targets:
  //   Emulator:  --dart-define=SAFERIDE_BASE_URL=http://10.0.2.2:8080/api/v1
  //   LAN device (no adb reverse): --dart-define=SAFERIDE_BASE_URL=http://<your-PC-LAN-IP>:8080/api/v1
  static const String baseUrl = String.fromEnvironment(
    'SAFERIDE_BASE_URL',
    defaultValue: 'http://localhost:8080/api/v1',
  );

  static const String mobileApiKey = String.fromEnvironment(
    'SAFERIDE_MOBILE_API_KEY',
    defaultValue: 'dev-mobile-api-key-change-in-production',
  );
}