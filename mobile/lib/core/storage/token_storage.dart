import 'dart:convert';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';

class TokenStorage {
  TokenStorage._();
  static final TokenStorage instance = TokenStorage._();

  final _storage = const FlutterSecureStorage();

  static const _accessTokenKey = 'saferide_access_token';
  static const _refreshTokenKey = 'saferide_refresh_token';
  static const _accessExpiresAtKey = 'saferide_access_expires_at';
  static const _userInfoKey = 'saferide_user_info';

  Future<void> saveToken({
    required String accessToken,
    required String refreshToken,
    required int accessTokenExpiresInSeconds,
  }) async {
    final expiresAt = DateTime.now()
        .add(Duration(seconds: accessTokenExpiresInSeconds))
        .millisecondsSinceEpoch;
    await _storage.write(key: _accessTokenKey, value: accessToken);
    await _storage.write(key: _refreshTokenKey, value: refreshToken);
    await _storage.write(key: _accessExpiresAtKey, value: expiresAt.toString());
  }

  Future<String?> getAccessToken() => _storage.read(key: _accessTokenKey);
  Future<String?> getRefreshToken() => _storage.read(key: _refreshTokenKey);

  Future<bool> isAccessTokenExpired() async {
    final raw = await _storage.read(key: _accessExpiresAtKey);
    if (raw == null) return true;
    final expiresAt = DateTime.fromMillisecondsSinceEpoch(int.parse(raw));
    // 30s safety buffer so a request in-flight doesn't die mid-air
    return DateTime.now().isAfter(expiresAt.subtract(const Duration(seconds: 30)));
  }

  Future<bool> hasStoredSession() async {
    final token = await getAccessToken();
    return token != null && token.isNotEmpty;
  }

  /// Caches the raw user JSON (id, email, fullName, role, active, suspended)
  /// alongside the tokens. This is what lets the splash screen route by
  /// role on a cold start / session restore, without a network round-trip —
  /// role itself never changes between sessions for a given account, only
  /// verification status does, and that's handled inside the rider home
  /// screen, not at the routing layer.
  Future<void> saveUserInfo(Map<String, dynamic> userInfoJson) async {
    await _storage.write(key: _userInfoKey, value: jsonEncode(userInfoJson));
  }

  Future<Map<String, dynamic>?> getUserInfo() async {
    final raw = await _storage.read(key: _userInfoKey);
    if (raw == null) return null;
    return jsonDecode(raw) as Map<String, dynamic>;
  }

  Future<void> clear() async {
    await _storage.delete(key: _accessTokenKey);
    await _storage.delete(key: _refreshTokenKey);
    await _storage.delete(key: _accessExpiresAtKey);
    await _storage.delete(key: _userInfoKey);
  }
}