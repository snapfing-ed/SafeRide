import "package:flutter/material.dart";
import "../../../core/theme/app_theme.dart";
import "../../../data/models/ride.dart";
import "../../../data/services/stomp_service.dart";
import "../../../data/services/ride_service.dart";

/// Shown immediately after createRide() succeeds. Subscribes to the same
/// /topic/rides/{id}/status channel the rider side already uses --
/// transitions forward on ACCEPTED, shows a clear message on CANCELLED
/// (rider declined, or the customer cancels here) or EXPIRED (no rider
/// responded within the backend's sweep timeout -- see RideService
/// .expireStaleRequests() javadoc on the backend).
class WaitingForRiderScreen extends StatefulWidget {
  final Ride initialRide;
  final void Function(Ride acceptedRide) onAccepted;
  final RideService? rideService;

  const WaitingForRiderScreen({
    super.key,
    required this.initialRide,
    required this.onAccepted,
    this.rideService,
  });

  @override
  State<WaitingForRiderScreen> createState() => _WaitingForRiderScreenState();
}

enum _EndState { none, cancelled, expired }

class _WaitingForRiderScreenState extends State<WaitingForRiderScreen> {
  late final RideService _rideService;
  late Ride _ride;
  StompSubscription? _statusSub;
  _EndState _endState = _EndState.none;
  bool _isCancelling = false;
  String? _cancelError;

  @override
  void initState() {
    super.initState();
    _rideService = widget.rideService ?? RideService();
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
      setState(() => _endState = _EndState.cancelled);
    } else if (updated.status == RideStatus.EXPIRED) {
      setState(() => _endState = _EndState.expired);
    }
  }

  Future<void> _cancelRequest() async {
    setState(() {
      _isCancelling = true;
      _cancelError = null;
    });
    try {
      await _rideService.cancelRide(_ride.id, reason: "Customer cancelled while waiting for a rider");
      if (!mounted) return;
      Navigator.of(context).pop();
    } on RideServiceException catch (e) {
      if (!mounted) return;
      setState(() {
        _isCancelling = false;
        _cancelError = e.message;
      });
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
              children: switch (_endState) {
                _EndState.none => _buildWaitingState(),
                _EndState.cancelled => _buildCancelledState(),
                _EndState.expired => _buildExpiredState(),
              },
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
      if (_cancelError != null) ...[
        const SizedBox(height: 12),
        Text(_cancelError!, style: const TextStyle(color: AppColors.error), textAlign: TextAlign.center),
      ],
      const SizedBox(height: 32),
      TextButton(
        onPressed: _isCancelling ? null : _cancelRequest,
        child: _isCancelling
            ? const SizedBox(
                width: 18, height: 18,
                child: CircularProgressIndicator(strokeWidth: 2, color: AppColors.error),
              )
            : const Text("Cancel Request", style: TextStyle(color: AppColors.error)),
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

  List<Widget> _buildExpiredState() {
    return [
      const Icon(Icons.timer_off_outlined, size: 56, color: AppColors.error),
      const SizedBox(height: 16),
      const Text(
        "No rider responded in time",
        style: TextStyle(fontSize: 20, fontWeight: FontWeight.bold),
      ),
      const SizedBox(height: 8),
      const Text(
        "Try requesting again -- a different rider may be available now.",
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
