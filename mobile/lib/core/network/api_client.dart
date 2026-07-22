import 'package:flutter/foundation.dart';
import 'package:dio/dio.dart';
import '../constants/api_constants.dart';
import '../storage/token_storage.dart';

/// Fired when a session is confirmed dead (refresh token also invalid/expired)
/// mid-session, from a reactive 401. Wire this up to navigation once
/// AuthProvider/SessionManager exists (Week 10 item). Until then, screens
/// making protected calls should still catch errors and handle them locally.
typedef SessionExpiredCallback = void Function();

class ApiClient {
  late final Dio dio;
  final TokenStorage _tokenStorage;

  static SessionExpiredCallback? onSessionExpired;

  // Endpoints that must NOT get a Bearer token — login/register happen
  // before one exists, refresh uses the refresh token in its body instead,
  // and health is public.
  static const _noAuthPaths = ['/auth/login', '/auth/register', '/auth/refresh', '/health'];

  // Ensures concurrent 401s (e.g. two requests firing near-simultaneously)
  // trigger exactly one refresh call, not one each.
  Future<bool>? _refreshInFlight;

  ApiClient({TokenStorage? tokenStorage})
      : _tokenStorage = tokenStorage ?? TokenStorage.instance {
    dio = Dio(BaseOptions(
      baseUrl: ApiConstants.baseUrl,
      connectTimeout: const Duration(seconds: 10),
      receiveTimeout: const Duration(seconds: 10),
      headers: {
        'Accept': 'application/json',
        'X-Api-Key': ApiConstants.mobileApiKey,
      },
    ));

    dio.interceptors.add(InterceptorsWrapper(
      onRequest: (options, handler) async {
        debugPrint('--- Request ---');
        debugPrint('Path: ${options.path}');
        debugPrint('Headers: ${options.headers}');
        
        if (!_noAuthPaths.any((p) => options.path.contains(p))) {
          final token = await _tokenStorage.getAccessToken();
          if (token != null && token.isNotEmpty) {
            options.headers['Authorization'] = 'Bearer $token';
          }
        }
        handler.next(options);
      },
      onError: (error, handler) async {
        final isAuthEndpoint =
        _noAuthPaths.any((p) => error.requestOptions.path.contains(p));

        if (error.response?.statusCode == 401 && !isAuthEndpoint) {
          final refreshed = await _refreshAccessToken();
          if (refreshed) {
            try {
              final retryResponse = await _retry(error.requestOptions);
              return handler.resolve(retryResponse);
            } catch (_) {
              // Retry itself failed — fall through, surface original error.
            }
          } else {
            await _tokenStorage.clear();
            onSessionExpired?.call();
          }
        }
        handler.next(error);
      },
    ));
  }

  Future<bool> _refreshAccessToken() {
    return _refreshInFlight ??= _doRefresh().whenComplete(() {
      _refreshInFlight = null;
    });
  }

  Future<bool> _doRefresh() async {
    final refreshToken = await _tokenStorage.getRefreshToken();
    if (refreshToken == null || refreshToken.isEmpty) return false;

    try {
      // Bare Dio, no interceptors — prevents recursive 401 handling if
      // the refresh call itself somehow errors out with a 401.
      final plainDio = Dio(BaseOptions(
        baseUrl: ApiConstants.baseUrl,
        headers: {
          'Accept': 'application/json',
          'X-Mobile-Api-Key': ApiConstants.mobileApiKey,
        },
      ));
      final response = await plainDio.post(
        '/auth/refresh',
        data: {'refreshToken': refreshToken},
      );
      final data = response.data['data'] as Map<String, dynamic>;
      await _tokenStorage.saveToken(
        accessToken: data['accessToken'] as String,
        refreshToken: data['refreshToken'] as String,
        accessTokenExpiresInSeconds: data['accessTokenExpiresIn'] as int,
      );
      return true;
    } catch (_) {
      return false;
    }
  }

  Future<Response> _retry(RequestOptions requestOptions) async {
    final token = await _tokenStorage.getAccessToken();
    final options = Options(
      method: requestOptions.method,
      headers: {
        ...requestOptions.headers,
        if (token != null) 'Authorization': 'Bearer $token',
      },
    );
    return dio.request(
      requestOptions.path,
      data: requestOptions.data,
      queryParameters: requestOptions.queryParameters,
      options: options,
    );
  }
}