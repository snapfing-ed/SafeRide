import 'dart:io';

import 'package:dio/dio.dart';
import '../../core/network/api_client.dart';
import '../models/rider_profile.dart';
import '../models/document.dart';

class RiderServiceException implements Exception {
  final String message;
  final int? statusCode;
  RiderServiceException(this.message, {this.statusCode});
  @override
  String toString() => message;
}

class RiderService {
  final ApiClient _apiClient;

  RiderService({ApiClient? apiClient}) : _apiClient = apiClient ?? ApiClient();

  Future<RiderProfile> registerProfile({required String licenseNumber}) async {
    try {
      final response = await _apiClient.dio.post(
        '/rider/register',
        data: {'licenseNumber': licenseNumber},
      );
      final data = response.data['data'] as Map<String, dynamic>;
      return RiderProfile.fromJson(data);
    } on DioException catch (e) {
      throw RiderServiceException(_extractErrorMessage(e), statusCode: e.response?.statusCode);
    }
  }

  Future<RiderProfile> getProfile() async {
    try {
      final response = await _apiClient.dio.get('/rider/profile');
      final data = response.data['data'] as Map<String, dynamic>;
      return RiderProfile.fromJson(data);
    } on DioException catch (e) {
      throw RiderServiceException(_extractErrorMessage(e), statusCode: e.response?.statusCode);
    }
  }

  Future<RiderProfile> goOnline() async {
    try {
      final response = await _apiClient.dio.post('/rider/online');
      final data = response.data['data'] as Map<String, dynamic>;
      return RiderProfile.fromJson(data);
    } on DioException catch (e) {
      throw RiderServiceException(_extractErrorMessage(e), statusCode: e.response?.statusCode);
    }
  }

  Future<RiderProfile> goOffline() async {
    try {
      final response = await _apiClient.dio.post('/rider/offline');
      final data = response.data['data'] as Map<String, dynamic>;
      return RiderProfile.fromJson(data);
    } on DioException catch (e) {
      throw RiderServiceException(_extractErrorMessage(e), statusCode: e.response?.statusCode);
    }
  }

  Future<DocumentUploadResponse> uploadDocument({
    required SafeRideDocumentType type,
    required File file,
    void Function(double progress)? onProgress,
  }) async {
    try {
      final fileName = file.path.split('/').last;
      final formData = FormData.fromMap({
        'file': await MultipartFile.fromFile(file.path, filename: fileName),
      });

      final response = await _apiClient.dio.post(
        '/rider/documents/upload',
        queryParameters: {'type': type.apiValue},
        data: formData,
        onSendProgress: (sent, total) {
          if (total > 0) onProgress?.call(sent / total);
        },
      );

      final data = response.data['data'] as Map<String, dynamic>;
      return DocumentUploadResponse.fromJson(data);
    } on DioException catch (e) {
      throw RiderServiceException(_extractErrorMessage(e), statusCode: e.response?.statusCode);
    }
  }

  Future<List<DocumentUploadResponse>> getDocuments() async {
    try {
      final response = await _apiClient.dio.get('/rider/documents');
      final data = response.data['data'] as List;
      return data
          .map((e) => DocumentUploadResponse.fromJson(e as Map<String, dynamic>))
          .toList();
    } on DioException catch (e) {
      throw RiderServiceException(_extractErrorMessage(e), statusCode: e.response?.statusCode);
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