import "package:flutter/foundation.dart";
import "package:dio/dio.dart";
import "../../core/network/api_client.dart";
import "../../core/storage/token_storage.dart";
import "../models/auth_response.dart";
import "push_notification_service.dart";

class AuthException implements Exception {
  final String message;
  AuthException(this.message);
  @override
  String toString() => message;
}

class AuthService {
  final ApiClient _apiClient;
  final TokenStorage _tokenStorage;

  AuthService({ApiClient? apiClient, TokenStorage? tokenStorage})
      : _apiClient = apiClient ?? ApiClient(),
        _tokenStorage = tokenStorage ?? TokenStorage.instance;

  Future<AuthResponse> login({
    required String email,
    required String password,
  }) async {
    try {
      final response = await _apiClient.dio.post(
        "/auth/login",
        data: {"email": email, "password": password},
      );
      final data = response.data["data"] as Map<String, dynamic>;
      final authResponse = AuthResponse.fromJson(data);
      await _tokenStorage.saveToken(
        accessToken: authResponse.accessToken,
        refreshToken: authResponse.refreshToken,
        accessTokenExpiresInSeconds: authResponse.accessTokenExpiresIn,
      );
      await _tokenStorage.saveUserInfo(data["user"] as Map<String, dynamic>);
      await PushNotificationService.instance.registerCurrentToken();
      return authResponse;
    } on DioException catch (e) {
      throw AuthException(_extractErrorMessage(e));
    }
  }

  Future<AuthResponse> register({
    required String firstName,
    required String lastName,
    required String email,
    required String password,
    required String phoneNumber,
    required String role,
  }) async {
    try {
      final response = await _apiClient.dio.post(
        "/auth/register",
        data: {
          "firstName": firstName,
          "lastName": lastName,
          "email": email,
          "password": password,
          // Backend treats phoneNumber as optional -- send null instead of
          // an empty string so it doesn't collide with a real @Pattern check.
          "phoneNumber": phoneNumber.isEmpty ? null : phoneNumber,
          "role": role,
        },
      );
      final data = response.data["data"] as Map<String, dynamic>;
      final authResponse = AuthResponse.fromJson(data);
      await _tokenStorage.saveToken(
        accessToken: authResponse.accessToken,
        refreshToken: authResponse.refreshToken,
        accessTokenExpiresInSeconds: authResponse.accessTokenExpiresIn,
      );
      await _tokenStorage.saveUserInfo(data["user"] as Map<String, dynamic>);
      await PushNotificationService.instance.registerCurrentToken();
      return authResponse;
    } on DioException catch (e) {
      throw AuthException(_extractErrorMessage(e));
    }
  }

  /// The real route-guard check. Not "does a token exist" --
  /// "is there a token that will actually work right now."
  /// Expired access token gets silently refreshed using the refresh
  /// token; only a hard failure (refresh token also dead/revoked)
  /// results in being sent back to Login.
  Future<bool> hasValidSession() async {
    final hasSession = await _tokenStorage.hasStoredSession();
    if (!hasSession) return false;

    final expired = await _tokenStorage.isAccessTokenExpired();
    if (!expired) return true;

    return await _tryRefresh();
  }

  /// Reads the locally cached user (id, role, email, etc.) saved at
  /// login/register time. Returns null if nothing's cached yet -- callers
  /// (e.g. splash screen) should treat that as "can't route by role,
  /// fall back to login" rather than guessing.
  Future<UserInfo?> getCachedUserInfo() async {
    final json = await _tokenStorage.getUserInfo();
    if (json == null) return null;
    return UserInfo.fromJson(json);
  }

  Future<bool> _tryRefresh() async {
    final refreshToken = await _tokenStorage.getRefreshToken();
    if (refreshToken == null || refreshToken.isEmpty) return false;

    try {
      final response = await _apiClient.dio.post(
        "/auth/refresh",
        data: {"refreshToken": refreshToken},
      );
      final data = response.data["data"] as Map<String, dynamic>;
      final authResponse = AuthResponse.fromJson(data);
      await _tokenStorage.saveToken(
        accessToken: authResponse.accessToken,
        refreshToken: authResponse.refreshToken,
        accessTokenExpiresInSeconds: authResponse.accessTokenExpiresIn,
      );
      await _tokenStorage.saveUserInfo(data["user"] as Map<String, dynamic>);
      return true;
    } on DioException {
      await _tokenStorage.clear();
      return false;
    }
  }

  Future<void> logout() async {
    await _tokenStorage.clear();
  }

  String _extractErrorMessage(DioException e) {
    final responseData = e.response?.data;
    debugPrint("--- Error Response ---");
    debugPrint("Status Code: ${e.response?.statusCode}");
    debugPrint("Data: $responseData");

    if (responseData is Map) {
      final error = responseData["error"];
      final message = responseData["message"];
      if (error != null && error.toString().isNotEmpty) return error.toString();
      if (message != null) return message.toString();
    }
    switch (e.type) {
      case DioExceptionType.connectionTimeout:
      case DioExceptionType.receiveTimeout:
        return "Connection timed out. Check your network and try again.";
      case DioExceptionType.connectionError:
        return "Cannot reach SafeRide servers. Check your connection.";
      default:
        return "Request failed. Please try again.";
    }
  }
}
