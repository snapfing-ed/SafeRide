import 'package:dio/dio.dart';
import '../../core/network/api_client.dart';
import '../models/nearby_rider.dart';

class NearbyRidersException implements Exception {
  final String message;
  NearbyRidersException(this.message);

  @override
  String toString() => message;
}

/// Calls GET /location/nearby-riders. Self-constructs its ApiClient by
/// default (same pattern as AuthService) so screens don't need to wire
/// one up manually; pass one in for tests.
class NearbyRidersService {
  final ApiClient _apiClient;

  NearbyRidersService([ApiClient? apiClient]) : _apiClient = apiClient ?? ApiClient();

  Future<List<NearbyRider>> fetchNearbyRiders({
    required double lat,
    required double lng,
    double radiusKm = 5.0,
  }) async {
    try {
      final response = await _apiClient.dio.get(
        '/location/nearby-riders',
        queryParameters: {
          'lat': lat,
          'lng': lng,
          'radiusKm': radiusKm,
        },
      );
      final data = response.data['data'] as List<dynamic>;
      return data
          .map((json) => NearbyRider.fromJson(json as Map<String, dynamic>))
          .toList();
    } on DioException catch (e) {
      throw NearbyRidersException(
        (e.response?.data is Map ? e.response?.data['message'] as String? : null) ??
            'Could not load nearby riders.',
      );
    }
  }
}
