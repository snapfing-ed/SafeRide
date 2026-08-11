import 'dart:async';
import 'dart:ui';
import 'package:flutter_background_service/flutter_background_service.dart';
import 'package:flutter_background_service_android/flutter_background_service_android.dart';
import 'package:geolocator/geolocator.dart';
import 'package:dio/dio.dart';
import '../../core/network/api_client.dart';

/// Posts the rider's GPS position to the backend every 5 seconds while
/// online, from a real Android foreground service (survives the app being
/// minimized or the screen turning off). Matches the backend's
/// LocationUpdateRequest shape and its MIN_UPDATE_INTERVAL_SECONDS=3 rate
/// limit — 5s stays safely above that floor.


@pragma('vm:entry-point')
class BackgroundLocationService {
  static const _notificationChannelId = 'saferide_location_channel';
  static const _notificationId = 888;

  static Future<void> initialize() async {
    final service = FlutterBackgroundService();

    await service.configure(
      androidConfiguration: AndroidConfiguration(
        onStart: _onStart,
        autoStart: false, // started explicitly when rider goes online
        isForegroundMode: true,
        notificationChannelId: _notificationChannelId,
        initialNotificationTitle: 'SafeRide',
        initialNotificationContent: 'Sharing your location while online',
        foregroundServiceNotificationId: _notificationId,
        foregroundServiceTypes: [AndroidForegroundType.location],
      ),
      iosConfiguration: IosConfiguration(
        autoStart: false,
        onForeground: _onStart,
        onBackground: _onIosBackground,
      ),
    );
  }

  static Future<void> start({String? activeRideId}) async {
    final service = FlutterBackgroundService();
    final isRunning = await service.isRunning();
    if (!isRunning) {
      await service.startService();
    }
    // rideId is passed in as invoke data so the running isolate can pick it
    // up without a restart when a ride is accepted mid-shift.
    service.invoke('setRideId', {'rideId': activeRideId});
  }

  static Future<void> stop() async {
    final service = FlutterBackgroundService();
    if (await service.isRunning()) {
      service.invoke('stop');
    }
  }

  @pragma('vm:entry-point')
  static void _onStart(ServiceInstance service) async {
    // DartPluginRegistrant.ensureInitialized(); -- removed, see GH issue #428 (main-isolate-only conflict)

    String? currentRideId;

    service.on('setRideId').listen((event) {
      currentRideId = event?['rideId'] as String?;
    });

    service.on('stop').listen((event) {
      service.stopSelf();
    });

    if (service is AndroidServiceInstance) {
      service.setAsForegroundService();
    }

    // Own ApiClient instance inside this isolate — the main isolate's
    // singleton doesn't cross isolate boundaries.
    final apiClient = ApiClient();

    Timer.periodic(const Duration(seconds: 5), (timer) async {
      if (service is AndroidServiceInstance) {
        final running = await service.isForegroundService();
        if (!running) {
          timer.cancel();
          return;
        }
      }

      try {
        final hasPermission = await Geolocator.checkPermission();
        if (hasPermission == LocationPermission.denied ||
            hasPermission == LocationPermission.deniedForever) {
          return;
        }

        final position = await Geolocator.getCurrentPosition(
          desiredAccuracy: LocationAccuracy.high,
        );

        final body = <String, dynamic>{
          'latitude': position.latitude,
          'longitude': position.longitude,
          'accuracy': position.accuracy,
          if (currentRideId != null) 'rideId': currentRideId,
        };

        await apiClient.dio.post('/location/update', data: body);

        if (service is AndroidServiceInstance) {
          service.setForegroundNotificationInfo(
            title: 'SafeRide',
            content: currentRideId != null
                ? 'Sharing your location for an active ride'
                : 'Sharing your location while online',
          );
        }
      } on DioException catch (_) {
        // Transient network failure — skip this tick, try again in 5s.
        // No retry queue yet; that's a documented deferral (see LocationService
        // javadoc referencing Week 15's offline-batch-flush plan).
      } catch (_) {
        // GPS unavailable this tick — skip, don't crash the service.
      }
    });
  }

  @pragma('vm:entry-point')
  static bool _onIosBackground(ServiceInstance service) {
    return true;
  }
}
