import 'package:geolocator/geolocator.dart';
import 'package:permission_handler/permission_handler.dart';

enum LocationPermissionResult {
  granted,
  foregroundOnlyDenied, // background permission specifically refused
  denied,
  deniedForever,
  serviceDisabled,
}

class LocationPermissionHelper {
  /// Two-step request, matching Android's actual permission model:
  /// step 1 gets foreground fine/coarse location, step 2 (only reachable
  /// after step 1 succeeds) gets ACCESS_BACKGROUND_LOCATION. Requesting
  /// both simultaneously is rejected outright on Android 10+.
  static Future<LocationPermissionResult> requestAll() async {
    final serviceEnabled = await Geolocator.isLocationServiceEnabled();
    if (!serviceEnabled) return LocationPermissionResult.serviceDisabled;

    var permission = await Geolocator.checkPermission();
    if (permission == LocationPermission.denied) {
      permission = await Geolocator.requestPermission();
    }
    if (permission == LocationPermission.deniedForever) {
      return LocationPermissionResult.deniedForever;
    }
    if (permission == LocationPermission.denied) {
      return LocationPermissionResult.denied;
    }

    // Foreground granted — now request background specifically.
    final backgroundStatus = await Permission.locationAlways.request();
    if (!backgroundStatus.isGranted) {
      return LocationPermissionResult.foregroundOnlyDenied;
    }

    // Android 13+ requires a separate runtime prompt for notifications —
    // the foreground service's persistent notification needs this or it
    // silently fails to display (service still runs, just invisible to
    // the user, which defeats the "visible to user" transparency goal).
    await Permission.notification.request();

    return LocationPermissionResult.granted;
  }

  /// Not part of the core permission grant, but Android's battery
  /// optimization can still kill the background isolate on some OEM
  /// skins (Xiaomi, Huawei, etc. are notorious) even with a valid
  /// foreground service. Best-effort request; declining doesn't block
  /// the rider from going online, it's just less reliable.
  static Future<void> requestIgnoreBatteryOptimizations() async {
    final status = await Permission.ignoreBatteryOptimizations.status;
    if (!status.isGranted) {
      await Permission.ignoreBatteryOptimizations.request();
    }
  }
}