import "dart:async";
import "package:flutter/material.dart";
import "package:google_maps_flutter/google_maps_flutter.dart";
import "package:geolocator/geolocator.dart";
import "../../../data/models/ride.dart";
import "../../../data/models/eta_result.dart";
import "../../../data/services/ride_service.dart";
import "../../../data/services/stomp_service.dart";
import "../../../data/services/background_location_service.dart";
import "../../../data/services/places_service.dart";
import "../../widgets/map_controls.dart";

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
  final PlacesService? placesService;

  const ActiveRideScreen({super.key, required this.initialRide, this.placesService});

  @override
  State<ActiveRideScreen> createState() => _ActiveRideScreenState();
}

class _ActiveRideScreenState extends State<ActiveRideScreen> {
  final _rideService = RideService();
  late final PlacesService _placesService;
  late Ride _ride;
  bool _busy = false;
  StompSubscription? _statusSub;

  GoogleMapController? _mapController;
  StreamSubscription<Position>? _positionSub;
  LatLng? _riderPosition;
  EtaResult? _eta;

  static const _pickupPin = BitmapDescriptor.hueGreen;
  static const _dropoffPin = BitmapDescriptor.hueOrange;

  @override
  void initState() {
    super.initState();
    _placesService = widget.placesService ?? PlacesService();
    _ride = widget.initialRide;
    _statusSub = StompService.instance.subscribe(
      '/topic/rides/${_ride.id}/status',
      _onStatusUpdate,
    );
    BackgroundLocationService.start(activeRideId: _ride.id);
    _startTrackingIfPermitted();
  }

  @override
  void dispose() {
    _statusSub?.cancel();
    _positionSub?.cancel();
    _mapController?.dispose();
    BackgroundLocationService.start(activeRideId: null);
    super.dispose();
  }

  /// Local GPS stream purely for THIS screen's map/polyline -- separate
  /// from BackgroundLocationService, which only posts positions to the
  /// backend and doesn't expose them back to the UI. Reuses whatever
  /// permission the background service already obtained; if somehow
  /// denied, the map still renders with pickup/dropoff pins, just no
  /// live rider marker or polyline (honesty rule -- no fabricated position).
  Future<void> _startTrackingIfPermitted() async {
    var permission = await Geolocator.checkPermission();
    if (permission == LocationPermission.denied) {
      permission = await Geolocator.requestPermission();
    }
    if (permission == LocationPermission.denied ||
        permission == LocationPermission.deniedForever) {
      return;
    }

    _positionSub = Geolocator.getPositionStream(
      locationSettings: const LocationSettings(
        accuracy: LocationAccuracy.high,
        distanceFilter: 10,
      ),
    ).listen(_onPositionUpdate);
  }

  void _onPositionUpdate(Position position) {
    if (!mounted) return;
    final latLng = LatLng(position.latitude, position.longitude);
    setState(() => _riderPosition = latLng);
    _refreshEta(latLng);
  }

  /// Mirrors CustomerTrackingScreen's target-switching logic, but from the
  /// rider's perspective: before starting the trip, the rider is heading
  /// to the pickup point; once IN_PROGRESS, they're heading to dropoff.
  double get _targetLat => _ride.status == RideStatus.IN_PROGRESS && _ride.dropoffLatitude != null
      ? _ride.dropoffLatitude!
      : _ride.pickupLatitude;

  double get _targetLng => _ride.status == RideStatus.IN_PROGRESS && _ride.dropoffLongitude != null
      ? _ride.dropoffLongitude!
      : _ride.pickupLongitude;

  Future<void> _refreshEta(LatLng riderPosition) async {
    try {
      final result = await _placesService.eta(
        originLat: riderPosition.latitude,
        originLng: riderPosition.longitude,
        destLat: _targetLat,
        destLng: _targetLng,
      );
      if (!mounted) return;
      setState(() => _eta = result);
    } on PlacesServiceException catch (_) {
      // ETA is supplementary -- don't interrupt the ride flow over it.
    }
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
    RideStatus.EXPIRED => ('Ride expired', ''),
    RideStatus.REQUESTED => ('Waiting for pickup', ''),
  };

  Set<Marker> _buildMarkers() {
    final markers = <Marker>{
      Marker(
        markerId: const MarkerId('pickup'),
        position: LatLng(_ride.pickupLatitude, _ride.pickupLongitude),
        icon: BitmapDescriptor.defaultMarkerWithHue(_pickupPin),
        infoWindow: const InfoWindow(title: 'Pickup'),
      ),
    };
    if (_ride.dropoffLatitude != null && _ride.dropoffLongitude != null) {
      markers.add(Marker(
        markerId: const MarkerId('dropoff'),
        position: LatLng(_ride.dropoffLatitude!, _ride.dropoffLongitude!),
        icon: BitmapDescriptor.defaultMarkerWithHue(_dropoffPin),
        infoWindow: const InfoWindow(title: 'Dropoff'),
      ));
    }
    return markers;
  }

  Set<Polyline> _buildPolylines() {
    if (_riderPosition == null) return {};
    return {
      Polyline(
        polylineId: const PolylineId('rider_to_target'),
        points: [_riderPosition!, LatLng(_targetLat, _targetLng)],
        color: _RideColors.primary,
        width: 4,
        patterns: [PatternItem.dash(12), PatternItem.gap(8)],
      ),
    };
  }

  @override
  Widget build(BuildContext context) {
    final (title, subtitle) = _statusCopy;

    return Scaffold(
      backgroundColor: _RideColors.surface,
      body: Stack(
        children: [
          Positioned.fill(child: _buildMap()),
          SafeArea(
            child: Column(
              children: [
                _buildTopBar(),
                const Spacer(),
                _buildBottomSheet(title, subtitle),
              ],
            ),
          ),
          Positioned(
            right: 16,
            bottom: 260,
            child: MapControls(
              controller: _mapController,
              onLocatePressed: () {
                if (_riderPosition != null) {
                  _mapController?.animateCamera(CameraUpdate.newLatLng(_riderPosition!));
                }
              },
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildMap() {
    return GoogleMap(
      initialCameraPosition: CameraPosition(
        target: LatLng(_ride.pickupLatitude, _ride.pickupLongitude),
        zoom: 14,
      ),
      markers: _buildMarkers(),
      polylines: _buildPolylines(),
      myLocationEnabled: true,
      myLocationButtonEnabled: false,
      zoomControlsEnabled: false,
      onMapCreated: (controller) => _mapController = controller,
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
          Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(title, style: const TextStyle(fontSize: 20, fontWeight: FontWeight.bold, color: _RideColors.onSurface)),
                    if (subtitle.isNotEmpty) ...[
                      const SizedBox(height: 4),
                      Text(subtitle, style: const TextStyle(fontSize: 13, color: _RideColors.onSurfaceVariant)),
                    ],
                  ],
                ),
              ),
              if (_eta != null)
                Column(
                  crossAxisAlignment: CrossAxisAlignment.end,
                  children: [
                    Text(_eta!.durationText, style: const TextStyle(fontWeight: FontWeight.bold, color: _RideColors.primary)),
                    Text(_eta!.distanceText, style: const TextStyle(fontSize: 12, color: _RideColors.onSurfaceVariant)),
                  ],
                ),
            ],
          ),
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
