class UserInfo {
  final String id;
  final String email;
  final String fullName;
  final String role;
  final bool active;
  final bool suspended;

  UserInfo({
    required this.id,
    required this.email,
    required this.fullName,
    required this.role,
    required this.active,
    required this.suspended,
  });

  factory UserInfo.fromJson(Map<String, dynamic> json) =>
      UserInfo(
        id: json['id'] as String,
        email: json['email'] as String,
        fullName: json['fullName'] as String,
        role: json['role'] as String,
        active: json['active'] as bool? ?? false,
        suspended: json['suspended'] as bool? ?? false,
      );
}

class AuthResponse {
  final String accessToken;
  final String refreshToken;
  final String tokenType;
  final int accessTokenExpiresIn;
  final int refreshTokenExpiresIn;
  final UserInfo user;

  AuthResponse({
    required this.accessToken,
    required this.refreshToken,
    required this.tokenType,
    required this.accessTokenExpiresIn,
    required this.refreshTokenExpiresIn,
    required this.user,
  });

  factory AuthResponse.fromJson(Map<String, dynamic> json) => AuthResponse(
    accessToken: json['accessToken'] as String,
    refreshToken: json['refreshToken'] as String,
    tokenType: json['tokenType'] as String? ?? 'Bearer',
    accessTokenExpiresIn: json['accessTokenExpiresIn'] as int,
    refreshTokenExpiresIn: json['refreshTokenExpiresIn'] as int,
    user: UserInfo.fromJson(json['user'] as Map<String, dynamic>),
  );
}