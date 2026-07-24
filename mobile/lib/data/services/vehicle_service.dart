import 'package:dio/dio.dart';
import '../../core/network/api_client.dart';
import '../models/vehicle.dart';

class VehicleServiceException implements Exception {
  final String message;
  final int? statusCode;
  VehicleServiceException(this.message, {this.statusCode});
  @override
  String toString() => message;
}

class VehicleService {
  final ApiClient _apiClient;
  VehicleService({ApiClient? apiClient}) : _apiClient = apiClient ?? ApiClient();

  Future<Vehicle> addVehicle({
    required String plateNumber,
    required String make,
    required String model,
    required int year,
    required String color,
  }) async {
    try {
      final response = await _apiClient.dio.post('/rider/vehicles', data: {
        'plateNumber': plateNumber,
        'make': make,
        'model': model,
        'year': year,
        'color': color,
      });
      return Vehicle.fromJson(response.data['data'] as Map<String, dynamic>);
    } on DioException catch (e) {
      throw VehicleServiceException(_extractErrorMessage(e), statusCode: e.response?.statusCode);
    }
  }

  Future<List<Vehicle>> getVehicles() async {
    try {
      final response = await _apiClient.dio.get('/rider/vehicles');
      final data = response.data['data'] as List;
      return data.map((e) => Vehicle.fromJson(e as Map<String, dynamic>)).toList();
    } on DioException catch (e) {
      throw VehicleServiceException(_extractErrorMessage(e), statusCode: e.response?.statusCode);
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