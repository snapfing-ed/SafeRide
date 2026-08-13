import 'package:flutter/material.dart';
import 'package:google_maps_flutter/google_maps_flutter.dart';
import 'package:url_launcher/url_launcher.dart';
import '../../../core/theme/app_theme.dart';
import '../../../data/models/ride.dart';
import '../../../data/services/ride_service.dart';
import '../../widgets/secure_network_image.dart';

/// Shows a single past ride. Fetched fresh via GET /rides/{id} rather than
/// passed in from the history list, since only the single-ride endpoint
/// enriches vehicle details (see RideService.getRide() javadoc on the
/// backend -- vehicle lookup is opt-in per call site, not done for lists).
class TripDetailsScreen extends StatefulWidget {
  final String rideId;
  final RideService? rideService;

  const TripDetailsScreen({super.key, required this.rideId, this.rideService});

  @override
  State<TripDetailsScreen> createState() => _TripDetailsScreenState();
}

class _TripDetailsScreenState extends State<TripDetailsScreen> {
  late final RideService _rideService;
  Ride? _ride;
  bool _isLoading = true;
  String? _loadError;

  @override
  void initState() {
    super.initState();
    _rideService = widget.rideService ?? RideService();
    _loadRide();
  }

  Future<void> _loadRide() async {
    setState(() {
      _isLoading = true;
      _loadError = null;
    });
    try {
      final ride = await _rideService.getRide(widget.rideId);
      if (!mounted) return;
      setState(() {
        _ride = ride;
        _isLoading = false;
      });
    } on RideServiceException catch (e) {
      if (!mounted) return;
      setState(() {
        _loadError = e.message;
        _isLoading = false;
      });
    }
  }

  Future<void> _callRider(String? phone) async {
    if (phone == null || phone.isEmpty) return;
    final uri = Uri(scheme: 'tel', path: phone);
    if (await canLaunchUrl(uri)) {
      await launchUrl(uri);
    }
  }

  String _formatTime(DateTime? dt) {
    if (dt == null) return '--';
    final hour12 = dt.hour % 12 == 0 ? 12 : dt.hour % 12;
    final ampm = dt.hour < 12 ? 'AM' : 'PM';
    final minute = dt.minute.toString().padLeft(2, '0');
    return '$hour12:$minute $ampm';
  }

  String _formatDuration(Ride ride) {
    if (ride.startedAt == null || ride.completedAt == null) return '--';
    final mins = ride.completedAt!.difference(ride.startedAt!).inMinutes;
    return mins < 1 ? '<1 min' : '$mins min${mins == 1 ? '' : 's'}';
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: Colors.white,
      appBar: AppBar(
        title: const Text('Trip Details'),
        backgroundColor: Colors.white,
        foregroundColor: AppColors.primary,
        elevation: 0,
      ),
      body: _buildBody(),
    );
  }

  Widget _buildBody() {
    if (_isLoading) {
      return const Center(child: CircularProgressIndicator(color: AppColors.primary));
    }
    if (_loadError != null) {
      return Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Text(_loadError!, textAlign: TextAlign.center),
            const SizedBox(height: 12),
            TextButton(onPressed: _loadRide, child: const Text('Retry')),
          ],
        ),
      );
    }

    final ride = _ride!;
    final hasVehicle = ride.vehicleMake != null && ride.vehicleModel != null;

    return SingleChildScrollView(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          _buildMapPreview(ride),
          Padding(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                _buildFareCard(ride),
                const SizedBox(height: 12),
                if (ride.riderName != null) _buildDriverCard(ride, hasVehicle),
              ],
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildMapPreview(Ride ride) {
    final hasDropoff = ride.dropoffLatitude != null && ride.dropoffLongitude != null;
    final markers = <Marker>{
      Marker(
        markerId: const MarkerId('pickup'),
        position: LatLng(ride.pickupLatitude, ride.pickupLongitude),
        icon: BitmapDescriptor.defaultMarkerWithHue(BitmapDescriptor.hueGreen),
        infoWindow: const InfoWindow(title: 'Pickup'),
      ),
      if (hasDropoff)
        Marker(
          markerId: const MarkerId('dropoff'),
          position: LatLng(ride.dropoffLatitude!, ride.dropoffLongitude!),
          icon: BitmapDescriptor.defaultMarkerWithHue(BitmapDescriptor.hueOrange),
          infoWindow: const InfoWindow(title: 'Dropoff'),
        ),
    };

    // Straight line only -- no actual route/polyline is persisted for
    // completed rides yet (location pings during the ride aren't stored,
    // only broadcast live). This is a direct connector, not a real route.
    final polylines = hasDropoff
        ? {
            Polyline(
              polylineId: const PolylineId('pickup_to_dropoff'),
              points: [
                LatLng(ride.pickupLatitude, ride.pickupLongitude),
                LatLng(ride.dropoffLatitude!, ride.dropoffLongitude!),
              ],
              color: AppColors.primary,
              width: 3,
              patterns: [PatternItem.dash(10), PatternItem.gap(6)],
            ),
          }
        : <Polyline>{};

    return SizedBox(
      height: 260,
      child: Stack(
        children: [
          GoogleMap(
            initialCameraPosition: CameraPosition(
              target: LatLng(ride.pickupLatitude, ride.pickupLongitude),
              zoom: 14,
            ),
            markers: markers,
            polylines: polylines,
            zoomControlsEnabled: false,
            scrollGesturesEnabled: false,
            zoomGesturesEnabled: false,
            rotateGesturesEnabled: false,
            tiltGesturesEnabled: false,
          ),
          Positioned(
            top: 16,
            right: 16,
            child: Container(
              padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 8),
              decoration: BoxDecoration(
                color: Colors.white.withValues(alpha: 0.92),
                borderRadius: BorderRadius.circular(20),
                boxShadow: [BoxShadow(color: Colors.black.withValues(alpha: 0.1), blurRadius: 8)],
              ),
              child: Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Icon(
                    ride.status == RideStatus.COMPLETED ? Icons.check_circle : Icons.cancel,
                    size: 16,
                    color: ride.status == RideStatus.COMPLETED ? AppColors.primary : AppColors.error,
                  ),
                  const SizedBox(width: 6),
                  Text(
                    ride.status == RideStatus.COMPLETED ? 'Completed' : 'Cancelled',
                    style: const TextStyle(fontSize: 13, fontWeight: FontWeight.w600),
                  ),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildFareCard(Ride ride) {
    return Container(
      padding: const EdgeInsets.all(20),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(20),
        border: Border.all(color: AppColors.outlineVariant.withValues(alpha: 0.3)),
        boxShadow: [BoxShadow(color: Colors.black.withValues(alpha: 0.04), blurRadius: 16)],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text('TOTAL FARE', style: TextStyle(fontSize: 11, letterSpacing: 0.6, color: AppColors.onSurfaceVariant)),
                    const SizedBox(height: 4),
                    Text(
                      ride.fareAmount != null ? 'K ${ride.fareAmount!.toStringAsFixed(2)}' : '--',
                      style: const TextStyle(fontSize: 26, fontWeight: FontWeight.bold, color: AppColors.onSurface),
                    ),
                  ],
                ),
              ),
              Column(
                crossAxisAlignment: CrossAxisAlignment.end,
                children: [
                  Text('DURATION', style: TextStyle(fontSize: 11, letterSpacing: 0.6, color: AppColors.onSurfaceVariant)),
                  const SizedBox(height: 4),
                  Text(_formatDuration(ride), style: const TextStyle(fontSize: 18, fontWeight: FontWeight.w600)),
                ],
              ),
            ],
          ),
          const Divider(height: 32),
          Row(
            children: [
              Column(
                children: [
                  Container(
                    width: 14, height: 14,
                    decoration: const BoxDecoration(color: AppColors.primary, shape: BoxShape.circle),
                  ),
                  Container(width: 2, height: 28, color: AppColors.outlineVariant),
                ],
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(_formatTime(ride.createdAt), style: TextStyle(fontSize: 11, color: AppColors.onSurfaceVariant)),
                    Text(
                      ride.pickupAddress ?? 'Pickup location',
                      style: const TextStyle(fontWeight: FontWeight.w600),
                    ),
                  ],
                ),
              ),
            ],
          ),
          const SizedBox(height: 4),
          Row(
            children: [
              Container(
                width: 14, height: 14,
                decoration: const BoxDecoration(color: AppColors.error, shape: BoxShape.circle),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(_formatTime(ride.completedAt), style: TextStyle(fontSize: 11, color: AppColors.onSurfaceVariant)),
                    Text(
                      ride.dropoffAddress ?? 'Dropoff location',
                      style: const TextStyle(fontWeight: FontWeight.w600),
                    ),
                  ],
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }

  Widget _buildDriverCard(Ride ride, bool hasVehicle) {
    return Container(
      margin: const EdgeInsets.only(top: 12),
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: AppColors.outlineVariant.withValues(alpha: 0.3)),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Row(
            children: [
              ClipRRect(
                borderRadius: BorderRadius.circular(28),
                child: (hasVehicle && ride.vehiclePhotoUrl != null)
                    ? SecureNetworkImage(relativePath: ride.vehiclePhotoUrl!, width: 56, height: 56)
                    : Container(
                        width: 56, height: 56,
                        color: AppColors.surfaceContainerLow,
                        // No rider profile photo exists on the backend --
                        // placeholder icon, per the project's honesty rule.
                        child: const Icon(Icons.person, color: AppColors.primary, size: 28),
                      ),
              ),
              const SizedBox(width: 16),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(ride.riderName!, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w600)),
                    if (hasVehicle)
                      Text(
                        '${ride.vehicleMake} ${ride.vehicleModel}${ride.vehiclePlateNumber != null ? ' Â· ${ride.vehiclePlateNumber}' : ''}',
                        style: TextStyle(fontSize: 13, color: AppColors.onSurfaceVariant),
                      ),
                  ],
                ),
              ),
              if (ride.riderPhoneNumber != null)
                IconButton(
                  onPressed: () => _callRider(ride.riderPhoneNumber),
                  icon: const Icon(Icons.call, color: AppColors.primary),
                ),
            ],
          ),
        ],
      ),
    );
  }
}
