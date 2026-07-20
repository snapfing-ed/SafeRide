class ApiConstants {
  static const String baseUrl = 'http://localhost:8080/api/v1';

  static const String mobileApiKey = String.fromEnvironment(
    'SAFERIDE_MOBILE_API_KEY',
    defaultValue: 'dev-mobile-api-key-chage-in-production',
  );
}