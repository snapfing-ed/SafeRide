import 'package:flutter/foundation.dart';
import '../models/ride.dart';

/// Tracks pending ride-request notifications for the rider dashboard.
/// `count` backs the bell badge (unchanged contract from Week 12 Day 1-2).
/// `incoming` fires once per new request so the dashboard can show a popup —
/// it's set then should be cleared by the listener after handling it, not
/// left holding stale data.
class RideRequestCenter {
  RideRequestCenter._();
  static final RideRequestCenter instance = RideRequestCenter._();

  final ValueNotifier<int> count = ValueNotifier<int>(0);
  final ValueNotifier<RideRequestEvent?> incoming = ValueNotifier<RideRequestEvent?>(null);

  void addRequest(RideRequestEvent event) {
    count.value = count.value + 1;
    incoming.value = event;
  }

  /// Called after the popup has been shown/dismissed for the current event.
  void clearIncoming() => incoming.value = null;

  void clear() => count.value = 0;
}