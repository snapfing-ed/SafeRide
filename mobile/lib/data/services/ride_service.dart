import 'package:dio/dio.dart';
import '../../core/network/api_client.dart';
import '../models/ride.dart';
import '../models/fare_estimate.dart';
import '../models/rider_dashboard_stats.dart';

class RideServiceException implements Exception {
  final String message;
  final int? statusCode;
  RideServiceException(this.message, {this.statusCode});
  @override
  String toString() => message;
}

/// One page of ride history, mirroring the backend's Spring Data a Page shape.
class RideHistoryPage {
  final List<Ride> rides;
  final int totalPages;
  final int totalElements;
  final int pageNumber;
  final bool isLast;

  RideHistoryPage({
    required this.rides,
    required this.totalPages,
    required this.totalElements,
    required this.pageNumber,
    required this.isLast,
  });

  factory RideHistoryPage.fromJson(Map<String, dynamic> json) => RideHistoryPage(
    rides: (json['content'] as List)
        .map((e) => Ride.fromJson(e as Map<String, dynamic>))
        .toList(),
    totalPages: json['totalPages'] as int,
    totalElements: json['totalElements'] as int,
    pageNumber: json['number'] as int,
    isLast: json['last'] as bool,
  );
}

class RideService {
  final ApiClient _apiClient;

  RideService({ApiClient? apiClient}) : _apiClient = apiClient ?? ApiClient();

  /// GET /rides/estimate-fare -- straight-line estimate using the uniform
  /// platform fare_tiers, called the moment a dropoff is picked, before a
  /// rider is selected or the ride is requested. Not rider-specific.
  Future<FareEstimate> estimateFare({
    required double pickupLatitude,
    required double pickupLongitude,
    required double dropoffLatitude,
    required double dropoffLongitude,
  }) async {
    try {
      final response = await _apiClient.dio.get(
        '/rides/estimate-fare',
        queryParameters: {
          'pickupLatitude': pickupLatitude,
          'pickupLongitude': pickupLongitude,
          'dropoffLatitude': dropoffLatitude,
          'dropoffLongitude': dropoffLongitude,
        },
      );
      return FareEstimate.fromJson(response.data['data'] as Map<String, dynamic>);
    } on DioException catch (e) {
      throw RideServiceException(_extractErrorMessage(e), statusCode: e.response?.statusCode);
    }
  }

  /// POST /rides/request -- creates a new ride. If riderId is provided,
  /// the backend offers it to that specific rider only (see
  /// RideService.notifyTargetedRider on the backend); otherwise it
  /// broadcasts to every nearby online rider as before.
  Future<Ride> createRide({
    required double pickupLatitude,
    required double pickupLongitude,
    String? pickupAddress,
    double? dropoffLatitude,
    double? dropoffLongitude,
    String? dropoffAddress,
    String? riderId,
  }) async {
    try {
      final response = await _apiClient.dio.post(
        '/rides/request',
        data: {
          'pickupLatitude': pickupLatitude,
          'pickupLongitude': pickupLongitude,
          'pickupAddress': pickupAddress,
          'dropoffLatitude': dropoffLatitude,
          'dropoffLongitude': dropoffLongitude,
          'dropoffAddress': dropoffAddress,
          'riderId': riderId,
        },
      );
      return Ride.fromJson(response.data['data'] as Map<String, dynamic>);
    } on DioException catch (e) {
      throw RideServiceException(_extractErrorMessage(e), statusCode: e.response?.statusCode);
    }
  }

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

  /// POST /rides/{id}/rate -- score 1-5 required, review optional.
  /// Backend enforces: customer-only, ride must be COMPLETED, one rating
  /// per ride (see RatingService.rateRide validation chain).
  Future<void> rateRide(String rideId, {required int score, String? review}) async {
    try {
      await _apiClient.dio.post(
        '/rides/$rideId/rate',
        data: {'score': score, 'review': review},
      );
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

  /// GET /rides/history?page=&size= -- paginated, newest first (backend
  /// default sort). from/to are omitted here since the History screen
  /// shows all-time history with "Load More", not a date filter.
  Future<RideHistoryPage> getHistory({int page = 0, int size = 10}) async {
    try {
      final response = await _apiClient.dio.get(
        '/rides/history',
        queryParameters: {'page': page, 'size': size},
      );
      return RideHistoryPage.fromJson(response.data['data'] as Map<String, dynamic>);
    } on DioException catch (e) {
      throw RideServiceException(_extractErrorMessage(e), statusCode: e.response?.statusCode);
    }
  }

  Future<RiderDashboardStats> getDashboardStats() async {
    try {
      final response = await _apiClient.dio.get('/rides/dashboard-stats');
      return RiderDashboardStats.fromJson(response.data['data'] as Map<String, dynamic>);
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
