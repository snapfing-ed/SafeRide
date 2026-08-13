import 'package:dio/dio.dart';
import '../../core/network/api_client.dart';
import '../models/user_profile.dart';

class UserServiceException implements Exception {
  final String message;
  final int? statusCode;
  UserServiceException(this.message, {this.statusCode});
  @override
  String toString() => message;
}

class UserService {
  final ApiClient _apiClient;
  UserService({ApiClient? apiClient}) : _apiClient = apiClient ?? ApiClient();

  Future<UserProfile> getProfile() async {
    try {
      final response = await _apiClient.dio.get('/users/profile');
      return UserProfile.fromJson(response.data['data'] as Map<String, dynamic>);
    } on DioException catch (e) {
      throw UserServiceException(_extractErrorMessage(e), statusCode: e.response?.statusCode);
    }
  }

  Future<UserProfile> updateProfile({
    required String firstName,
    required String lastName,
    required String email,
    String? phoneNumber,
    String? emergencyContactName,
    String? emergencyContactPhone,
  }) async {
    try {
      final response = await _apiClient.dio.put('/users/profile', data: {
        'firstName': firstName,
        'lastName': lastName,
        'email': email,
        'phoneNumber': phoneNumber,
        'emergencyContactName': emergencyContactName,
        'emergencyContactPhone': emergencyContactPhone,
      });
      return UserProfile.fromJson(response.data['data'] as Map<String, dynamic>);
    } on DioException catch (e) {
      throw UserServiceException(_extractErrorMessage(e), statusCode: e.response?.statusCode);
    }
  }

  /// POST /users/profile/photo -- multipart, works for any role. See
  /// UserService.uploadProfilePhoto() javadoc on the backend.
  Future<UserProfile> uploadProfilePhoto(String filePath) async {
    try {
      final formData = FormData.fromMap({
        'file': await MultipartFile.fromFile(filePath),
      });
      final response = await _apiClient.dio.post('/users/profile/photo', data: formData);
      return UserProfile.fromJson(response.data['data'] as Map<String, dynamic>);
    } on DioException catch (e) {
      throw UserServiceException(_extractErrorMessage(e), statusCode: e.response?.statusCode);
    }
  }

  String _extractErrorMessage(DioException e) {
    final responseData = e.response?.data;
    if (responseData is Map) {
      final error = responseData['error'];
      final message = responseData['message'];
      if (error != null && error.toString().isNotEmpty) return error.toString();
      if (message != null) return message.toString();
    }
    switch (e.type) {
      case DioExceptionType.connectionTimeout:
      case DioExceptionType.receiveTimeout:
        return 'Connection timed out. Check your network and try again.';
      case DioExceptionType.connectionError:
        return 'Cannot reach SafeRide servers. Check your connection.';
      default:
        return 'Request failed. Please try again.';
    }
  }
}
