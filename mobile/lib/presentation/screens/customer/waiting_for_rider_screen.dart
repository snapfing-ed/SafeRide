import "package:flutter/material.dart";
import "../../../core/theme/app_theme.dart";
import "../../../data/models/ride.dart";
import "../../../data/services/stomp_service.dart";

/// Shown immediately after createRide() succeeds. Subscribes to the same
/// /topic/rides/{id}/status channel the rider side already uses --
/// transitions forward on ACCEPTED, shows a clear message and lets the
/// customer back out on CANCELLED (e.g. the targeted rider declined/
/// timed out -- backend doesn't yet have an explicit "rejected" status,
/// CANCELLED is what currently covers that case).
class WaitingForRiderScreen extends StatefulWidget {
  final Ride initialRide;
  final void Function(Ride acceptedRide) onAccepted;

  const WaitingForRiderScreen({
    super.key,
    required this.initialRide,
    required this.onAccepted,
  });

  @override
  State<WaitingForRiderScreen> createState() => _WaitingForRiderScreenState();
}

class _WaitingForRiderScreenState extends State<WaitingForRiderScreen> {
  late Ride _ride;
  StompSubscription? _statusSub;
  bool _cancelled = false;

  @override
  void initState() {
    super.initState();
    _ride = widget.initialRide;
    StompService.instance.connect();
    _statusSub = StompService.instance.subscribe(
      "/topic/rides/${_ride.id}/status",
      _onStatusUpdate,
    );
  }

  @override
  void dispose() {
    _statusSub?.cancel();
    super.dispose();
  }

  void _onStatusUpdate(Map<String, dynamic> payload) {
    if (!mounted) return;
    final updated = Ride.fromJson(payload);
    setState(() => _ride = updated);

    if (updated.status == RideStatus.ACCEPTED) {
      widget.onAccepted(updated);
    } else if (updated.status == RideStatus.CANCELLED) {
      setState(() => _cancelled = true);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: Colors.white,
      body: SafeArea(
        child: Center(
          child: Padding(
            padding: const EdgeInsets.all(24),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: _cancelled ? _buildCancelledState() : _buildWaitingState(),
            ),
          ),
        ),
      ),
    );
  }

  List<Widget> _buildWaitingState() {
    return [
      const SizedBox(
        width: 64, height: 64,
        child: CircularProgressIndicator(color: AppColors.primary, strokeWidth: 3),
      ),
      const SizedBox(height: 24),
      const Text(
        "Looking for your rider...",
        style: TextStyle(fontSize: 20, fontWeight: FontWeight.bold, color: AppColors.primary),
      ),
      const SizedBox(height: 8),
      Text(
        _ride.riderName != null
            ? "Waiting for ${_ride.riderName} to accept"
            : "Waiting for a nearby rider to accept",
        textAlign: TextAlign.center,
        style: const TextStyle(color: AppColors.onSurfaceVariant),
      ),
      const SizedBox(height: 32),
      TextButton(
        onPressed: () => Navigator.of(context).pop(),
        child: const Text("Cancel Request", style: TextStyle(color: AppColors.error)),
      ),
    ];
  }

  List<Widget> _buildCancelledState() {
    return [
      const Icon(Icons.cancel_outlined, size: 56, color: AppColors.error),
      const SizedBox(height: 16),
      const Text(
        "This ride was cancelled",
        style: TextStyle(fontSize: 20, fontWeight: FontWeight.bold),
      ),
      const SizedBox(height: 8),
      const Text(
        "The rider may be unavailable. Try requesting again.",
        textAlign: TextAlign.center,
        style: TextStyle(color: AppColors.onSurfaceVariant),
      ),
      const SizedBox(height: 24),
      ElevatedButton(
        onPressed: () => Navigator.of(context).pop(),
        style: ElevatedButton.styleFrom(backgroundColor: AppColors.primary, foregroundColor: Colors.white),
        child: const Text("Back to Home"),
      ),
    ];
  }
}
