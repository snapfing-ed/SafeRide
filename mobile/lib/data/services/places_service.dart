import "dart:math";
import "package:dio/dio.dart";
import "../../core/network/api_client.dart";
import "../models/place_prediction.dart";
import "../models/place_details.dart";
import "../models/reverse_geocode_result.dart";
import "../models/eta_result.dart";

class PlacesServiceException implements Exception {
  final String message;
  PlacesServiceException(this.message);
  @override
  String toString() => message;
}

class PlacesService {
  final ApiClient _apiClient;

  PlacesService({ApiClient? apiClient}) : _apiClient = apiClient ?? ApiClient();

  static String newSessionToken() {
    final random = Random.secure();
    return List.generate(16, (_) => random.nextInt(16).toRadixString(16)).join();
  }

  /// lat/lng bias results toward the customer's current position (20km
  /// radius, set server-side) instead of anywhere in Zambia -- pass the
  /// customer's current GPS position for meaningfully better accuracy.
  Future<List<PlacePrediction>> autocomplete({
    required String input,
    required String sessionToken,
    double? lat,
    double? lng,
  }) async {
    if (input.trim().isEmpty) return [];
    try {
      final response = await _apiClient.dio.get(
        "/places/autocomplete",
        queryParameters: {
          "input": input,
          "sessionToken": sessionToken,
          "lat": ?lat,
          "lng": ?lng,
        },
      );
      final data = response.data["data"] as List;
      return data.map((e) => PlacePrediction.fromJson(e as Map<String, dynamic>)).toList();
    } on DioException catch (e) {
      throw PlacesServiceException(_extractErrorMessage(e));
    }
  }

  Future<PlaceDetails> details({
    required String placeId,
    required String sessionToken,
  }) async {
    try {
      final response = await _apiClient.dio.get(
        "/places/details",
        queryParameters: {
          "placeId": placeId,
          "sessionToken": sessionToken,
        },
      );
      return PlaceDetails.fromJson(response.data["data"] as Map<String, dynamic>);
    } on DioException catch (e) {
      throw PlacesServiceException(_extractErrorMessage(e));
    }
  }

  Future<ReverseGeocodeResult> reverseGeocode({
    required double lat,
    required double lng,
  }) async {
    try {
      final response = await _apiClient.dio.get(
        "/places/reverse-geocode",
        queryParameters: {"lat": lat, "lng": lng},
      );
      return ReverseGeocodeResult.fromJson(response.data["data"] as Map<String, dynamic>);
    } on DioException catch (e) {
      throw PlacesServiceException(_extractErrorMessage(e));
    }
  }

  Future<EtaResult> eta({
    required double originLat,
    required double originLng,
    required double destLat,
    required double destLng,
  }) async {
    try {
      final response = await _apiClient.dio.get(
        "/places/eta",
        queryParameters: {
          "originLat": originLat,
          "originLng": originLng,
          "destLat": destLat,
          "destLng": destLng,
        },
      );
      return EtaResult.fromJson(response.data["data"] as Map<String, dynamic>);
    } on DioException catch (e) {
      throw PlacesServiceException(_extractErrorMessage(e));
    }
  }

  String _extractErrorMessage(DioException e) {
    final responseData = e.response?.data;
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
        return "Could not search locations. Please try again.";
    }
  }
}


