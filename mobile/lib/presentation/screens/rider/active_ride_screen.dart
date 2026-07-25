import 'package:flutter/material.dart';
import '../../../data/models/ride.dart';
import '../../../data/services/ride_service.dart';
import '../../../data/services/stomp_service.dart';
import '../../../data/services/background_location_service.dart';

class _RideColors {
  static const primary = Color(0xFF006139);
  static const primaryContainer = Color(0xFF0D7C4B);
  static const onPrimaryContainer = Color(0xFFB6FFCE);
  static const surface = Color(0xFFF8F9FF);
  static const surfaceContainerLowest = Color(0xFFFFFFFF);
  static const surfaceContainer = Color(0xFFE5EEFF);
  static const outlineVariant = Color(0xFFBECABE);
  static const onSurface = Color(0xFF0B1C30);
  static const onSurfaceVariant = Color(0xFF3F4941);
  static const error = Color(0xFFBA1A1A);
}

class ActiveRideScreen extends StatefulWidget {
  final Ride initialRide;

  const ActiveRideScreen({super.key, required this.initialRide});

  @override
  State<ActiveRideScreen> createState() => _ActiveRideScreenState();
}

class _ActiveRideScreenState extends State<ActiveRideScreen> {
  final _rideService = RideService();
  late Ride _ride;
  bool _busy = false;
  late final String _statusTopic;

  @override
  void initState() {
    super.initState();
    _ride = widget.initialRide;
    _statusTopic = '/topic/rides/${_ride.id}/status';
    StompService.instance.subscribe(_statusTopic, _onStatusUpdate);
    BackgroundLocationService.start(activeRideId: _ride.id);
  }

  @override
  void dispose() {
    StompService.instance.unsubscribe(_statusTopic);
    BackgroundLocationService.start(activeRideId: null);
    super.dispose();
  }

  void _onStatusUpdate(Map<String, dynamic> payload) {
    if (!mounted) return;
    setState(() => _ride = Ride.fromJson(payload));
    if (_ride.status == RideStatus.CANCELLED) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('This ride was cancelled.'), backgroundColor: _RideColors.error),
      );
      Navigator.of(context).pop();
    }
  }

  Future<void> _startRide() async {
    setState(() => _busy = true);
    try {
      final updated = await _rideService.startRide(_ride.id);
      if (!mounted) return;
      setState(() => _ride = updated);
    } on RideServiceException catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(e.message), backgroundColor: _RideColors.error),
      );
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Future<void> _completeRide() async {
    setState(() => _busy = true);
    try {
      final updated = await _rideService.completeRide(_ride.id);
      if (!mounted) return;
      setState(() => _ride = updated);
      await BackgroundLocationService.start(activeRideId: null);
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Ride completed.'), backgroundColor: Colors.green),
      );
      Navigator.of(context).pop();
    } on RideServiceException catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(e.message), backgroundColor: _RideColors.error),
      );
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Future<void> _cancelRide() async {
    final reason = await _promptCancelReason();
    if (reason == null || reason.trim().isEmpty) return;

    setState(() => _busy = true);
    try {
      await _rideService.cancelRide(_ride.id, reason: reason.trim());
      if (!mounted) return;
      await BackgroundLocationService.start(activeRideId: null);
      Navigator.of(context).pop();
    } on RideServiceException catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(e.message), backgroundColor: _RideColors.error),
      );
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Future<String?> _promptCancelReason() async {
    final controller = TextEditingController();
    return showDialog<String>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Cancel this ride?'),
        content: TextField(
          controller: controller,
          decoration: const InputDecoration(hintText: 'Reason for cancelling'),
          autofocus: true,
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(context).pop(),
            child: const Text('Keep Ride'),
          ),
          TextButton(
            onPressed: () => Navigator.of(context).pop(controller.text),
            child: const Text('Confirm Cancel', style: TextStyle(color: _RideColors.error)),
          ),
        ],
      ),
    );
  }

  // ─── Status → copy mapping ──────────────────────────────────────────

  (String, String) get _statusCopy => switch (_ride.status) {
    RideStatus.ACCEPTED => ('Heading to pickup', 'Navigate to the customer\'s pickup point'),
    RideStatus.IN_PROGRESS => ('Trip in progress', 'Heading to the dropoff location'),
    RideStatus.COMPLETED => ('Ride completed', 'This trip has ended'),
    RideStatus.CANCELLED => ('Ride cancelled', ''),
    RideStatus.REQUESTED => ('Waiting for pickup', ''),
  };

  @override
  Widget build(BuildContext context) {
    final (title, subtitle) = _statusCopy;

    return Scaffold(
      backgroundColor: _RideColors.surface,
      body: Stack(
        children: [
          // Map placeholder fills the top — live GPS/route drawing lands
          // in Day 5 once background location posting exists. A static
          // route line here would misrepresent tracking as live.
          Positioned.fill(child: _buildMapPlaceholder()),
          SafeArea(
            child: Column(
              children: [
                _buildTopBar(),
                const Spacer(),
                _buildBottomSheet(title, subtitle),
              ],
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildTopBar() {
    return Padding(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
      child: Row(
        children: [
          _circleButton(
            icon: Icons.arrow_back,
            onTap: () => Navigator.of(context).maybePop(),
          ),
          const Spacer(),
          if (_ride.status == RideStatus.ACCEPTED || _ride.status == RideStatus.IN_PROGRESS)
            _circleButton(icon: Icons.sos, color: _RideColors.error, onTap: () {
              // SOS wiring is out of scope here — incident/ package doesn't
              // exist yet. Placeholder tap target only.
              ScaffoldMessenger.of(context).showSnackBar(
                const SnackBar(content: Text('Emergency contact feature coming soon.')),
              );
            }),
        ],
      ),
    );
  }

  Widget _circleButton({required IconData icon, required VoidCallback onTap, Color? color}) {
    return Material(
      color: _RideColors.surfaceContainerLowest,
      shape: const CircleBorder(),
      elevation: 2,
      child: InkWell(
        customBorder: const CircleBorder(),
        onTap: onTap,
        child: Padding(
          padding: const EdgeInsets.all(10),
          child: Icon(icon, color: color ?? _RideColors.primary),
        ),
      ),
    );
  }

  Widget _buildMapPlaceholder() {
    return Container(
      color: _RideColors.surfaceContainer,
      child: Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(Icons.map_outlined, size: 64, color: _RideColors.primary.withOpacity(0.3)),
            const SizedBox(height: 8),
            Text(
              'Live route tracking coming soon',
              style: TextStyle(color: _RideColors.onSurfaceVariant),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildBottomSheet(String title, String subtitle) {
    return Container(
      width: double.infinity,
      decoration: const BoxDecoration(
        color: _RideColors.surfaceContainerLowest,
        borderRadius: BorderRadius.vertical(top: Radius.circular(24)),
        boxShadow: [BoxShadow(color: Colors.black12, blurRadius: 30, offset: Offset(0, -8))],
      ),
      padding: const EdgeInsets.fromLTRB(20, 12, 20, 24),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Center(
            child: Container(
              width: 48,
              height: 5,
              margin: const EdgeInsets.only(bottom: 16),
              decoration: BoxDecoration(
                color: _RideColors.outlineVariant,
                borderRadius: BorderRadius.circular(4),
              ),
            ),
          ),
          Text(title, style: const TextStyle(fontSize: 20, fontWeight: FontWeight.bold, color: _RideColors.onSurface)),
          if (subtitle.isNotEmpty) ...[
            const SizedBox(height: 4),
            Text(subtitle, style: const TextStyle(fontSize: 13, color: _RideColors.onSurfaceVariant)),
          ],
          const SizedBox(height: 20),
          _buildRoutePoints(),
          const SizedBox(height: 24),
          _buildActions(),
        ],
      ),
    );
  }

  Widget _buildRoutePoints() {
    return Column(
      children: [
        _routeRow(
          dotColor: _RideColors.primary,
          label: 'Pickup',
          address: _ride.pickupAddress ?? 'Location shared',
        ),
        Padding(
          padding: const EdgeInsets.only(left: 5),
          child: Container(width: 2, height: 24, color: _RideColors.outlineVariant),
        ),
        _routeRow(
          dotColor: Colors.white,
          dotBorder: _RideColors.primary,
          label: 'Dropoff',
          address: _ride.dropoffAddress ?? 'Not specified',
        ),
      ],
    );
  }

  Widget _routeRow({
    required Color dotColor,
    Color? dotBorder,
    required String label,
    required String address,
  }) {
    return Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Container(
          width: 12,
          height: 12,
          margin: const EdgeInsets.only(top: 4),
          decoration: BoxDecoration(
            color: dotColor,
            shape: BoxShape.circle,
            border: dotBorder != null ? Border.all(color: dotBorder, width: 2) : null,
          ),
        ),
        const SizedBox(width: 16),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(label, style: const TextStyle(fontSize: 11, color: _RideColors.onSurfaceVariant, letterSpacing: 0.5)),
              const SizedBox(height: 2),
              Text(address, style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w600, color: _RideColors.onSurface)),
            ],
          ),
        ),
      ],
    );
  }

  Widget _buildActions() {
    if (_ride.status == RideStatus.ACCEPTED) {
      return Column(
        children: [
          _primaryButton('Start Ride', Icons.play_arrow, _startRide, _RideColors.primary),
          const SizedBox(height: 10),
          _textButton('Cancel Ride', _cancelRide),
        ],
      );
    }
    if (_ride.status == RideStatus.IN_PROGRESS) {
      return Column(
        children: [
          _primaryButton('Complete Ride', Icons.flag, _completeRide, Colors.blue),
        ],
      );
    }
    return const SizedBox.shrink();
  }

  Widget _primaryButton(String label, IconData icon, VoidCallback onPressed, Color color) {
    return SizedBox(
      width: double.infinity,
      height: 56,
      child: ElevatedButton.icon(
        onPressed: _busy ? null : onPressed,
        style: ElevatedButton.styleFrom(
          backgroundColor: color,
          foregroundColor: Colors.white,
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(28)),
          elevation: 2,
        ),
        icon: _busy
            ? const SizedBox(
          width: 20, height: 20,
          child: CircularProgressIndicator(strokeWidth: 2.5, valueColor: AlwaysStoppedAnimation(Colors.white)),
        )
            : Icon(icon),
        label: Text(label, style: const TextStyle(fontSize: 17, fontWeight: FontWeight.w600)),
      ),
    );
  }

  Widget _textButton(String label, VoidCallback onPressed) {
    return TextButton(
      onPressed: _busy ? null : onPressed,
      child: Text(label, style: const TextStyle(color: _RideColors.error, fontWeight: FontWeight.w600)),
    );
  }
}