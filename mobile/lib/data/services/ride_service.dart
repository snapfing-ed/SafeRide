import 'package:dio/dio.dart';
import '../../core/network/api_client.dart';
import '../models/ride.dart';

class RideServiceException implements Exception {
  final String message;
  final int? statusCode;
  RideServiceException(this.message, {this.statusCode});
  @override
  String toString() => message;
}

class RideService {
  final ApiClient _apiClient;

  RideService({ApiClient? apiClient}) : _apiClient = apiClient ?? ApiClient();

  Future<Ride> acceptRide(String rideId) => _post('/rides/$rideId/accept');
  Future<Ride> startRide(String rideId) => _post('/rides/$rideId/start');
  Future<Ride> completeRide(String rideId) => _post('/rides/$rideId/complete');

  Future<Ride> cancelRide(String rideId, {required String reason}) async {
    try {
      final response = await _apiClient.dio.post(
        '/rides/$rideId/cancel',
        data: {'reason': reason},
      );
      return Ride.fromJson(response.data['data'] as Map<String, dynamic>);
    } on DioException catch (e) {
      throw RideServiceException(_extractErrorMessage(e), statusCode: e.response?.statusCode);
    }
  }

  Future<Ride> getRide(String rideId) async {
    try {
      final response = await _apiClient.dio.get('/rides/$rideId');
      return Ride.fromJson(response.data['data'] as Map<String, dynamic>);
    } on DioException catch (e) {
      throw RideServiceException(_extractErrorMessage(e), statusCode: e.response?.statusCode);
    }
  }

  Future<List<Ride>> getActiveRides() async {
    try {
      final response = await _apiClient.dio.get('/rides/active');
      final data = response.data['data'] as List;
      return data.map((e) => Ride.fromJson(e as Map<String, dynamic>)).toList();
    } on DioException catch (e) {
      throw RideServiceException(_extractErrorMessage(e), statusCode: e.response?.statusCode);
    }
  }

  Future<Ride> _post(String path) async {
    try {
      final response = await _apiClient.dio.post(path);
      return Ride.fromJson(response.data['data'] as Map<String, dynamic>);
    } on DioException catch (e) {
      throw RideServiceException(_extractErrorMessage(e), statusCode: e.response?.statusCode);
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