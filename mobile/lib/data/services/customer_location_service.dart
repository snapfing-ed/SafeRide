import 'package:geolocator/geolocator.dart';

/// Thrown when location can't be obtained — permission denied, service
/// disabled, or the platform refuses the request. Screens should catch
/// this and show a clear "enable location" prompt rather than a generic error.
class LocationException implements Exception {
  final String message;
  LocationException(this.message);

  @override
  String toString() => message;
}

/// Wraps the device GPS for the customer app. This is read-only from the
/// customer's perspective — customers don't broadcast their position to
/// other riders, they just need it locally to center the map and to send
/// as the pickup point when requesting a ride. Rider-side location
/// broadcasting is handled separately (Java Android app, Week 7 WebSocket layer).
class CustomerLocationService {
  /// Checks permission status and requests it if not yet granted.
  /// Throws [LocationException] with a message suitable for direct display
  /// if permission is permanently denied or location services are off.
  Future<void> ensurePermission() async {
    final serviceEnabled = await Geolocator.isLocationServiceEnabled();
    if (!serviceEnabled) {
      throw LocationException(
        'Location services are turned off. Please enable location to see nearby riders.',
      );
    }

    LocationPermission permission = await Geolocator.checkPermission();

    if (permission == LocationPermission.denied) {
      permission = await Geolocator.requestPermission();
      if (permission == LocationPermission.denied) {
        throw LocationException(
          'Location permission is required to find riders near you.',
        );
      }
    }

    if (permission == LocationPermission.deniedForever) {
      throw LocationException(
        'Location permission was permanently denied. Enable it in your device settings to continue.',
      );
    }
  }

  /// Gets a single current position. Call [ensurePermission] first, or
  /// this will throw if permission hasn't been granted yet.
  Future<Position> getCurrentPosition() async {
    await ensurePermission();
    return Geolocator.getCurrentPosition(
      locationSettings: const LocationSettings(
        accuracy: LocationAccuracy.high,
      ),
    );
  }

  /// Streams position updates — useful if the home screen map should
  /// re-center as the customer moves before they've requested a ride.
  /// Cancel the subscription in the screen's dispose().
  Stream<Position> watchPosition({int distanceFilterMeters = 10}) {
    return Geolocator.getPositionStream(
      locationSettings: LocationSettings(
        accuracy: LocationAccuracy.high,
        distanceFilter: distanceFilterMeters,
      ),
    );
  }
}