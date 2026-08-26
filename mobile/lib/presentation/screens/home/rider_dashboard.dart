import 'dart:async';
import 'package:flutter/material.dart';
import '../../../data/models/rider_profile.dart';
import '../../../data/services/rider_service.dart';
import '../../../data/services/ride_request_center.dart';
import '../../../data/models/ride.dart';
import '../../../data/models/rider_dashboard_stats.dart';
import '../../../data/services/ride_service.dart';
import '../../../data/services/stomp_service.dart';
import 'package:google_maps_flutter/google_maps_flutter.dart';
import 'package:geolocator/geolocator.dart';
import '../../widgets/ride_request_popup.dart';
import '../rider/active_ride_screen.dart';
import '../../../core/permissions/location_permission_helper.dart';
import '../../../data/services/background_location_service.dart';

/// SafeRide green identity, matching the approved dashboard mockup.
/// Scoped to this file — not merged into the shared app theme yet.
class _DashboardColors {
  static const primary = Color(0xFF006139);
  static const primaryContainer = Color(0xFF0D7C4B);
  static const onPrimaryContainer = Color(0xFFB6FFCE);
  static const secondaryContainer = Color(0xFFFCAB28);
  static const onSecondaryContainer = Color(0xFF694300);
  static const surface = Color(0xFFF8F9FF);
  static const surfaceContainerLowest = Color(0xFFFFFFFF);
  static const surfaceContainer = Color(0xFFE5EEFF);
  static const outlineVariant = Color(0xFFBECABE);
  static const onSurface = Color(0xFF0B1C30);
  static const onSurfaceVariant = Color(0xFF3F4941);
  static const error = Color(0xFFBA1A1A);
}

/// Rider home dashboard — shown once a rider's profile is APPROVED.
/// Online/offline toggle, ride stats, rating, and a notification badge
/// for incoming ride requests (wired to live WebSocket data in Day 3-4).
class RiderDashboard extends StatefulWidget {
  final RiderProfile profile;
  final ValueChanged<RiderProfile> onProfileUpdated;

  const RiderDashboard({
    super.key,
    required this.profile,
    required this.onProfileUpdated,
  });

  @override
  State<RiderDashboard> createState() => _RiderDashboardState();
}

class _RiderDashboardState extends State<RiderDashboard>
    with SingleTickerProviderStateMixin {
  final _riderService = RiderService();
  bool _togglingOnline = false;
  final _rideService = RideService();
  StompSubscription? _requestSub;

  late final AnimationController _pulseController;
  
  GoogleMapController? _mapController;
  StreamSubscription<Position>? _positionStream;
  LatLng? _currentPosition;

  RiderDashboardStats? _stats;
  bool _isLoadingStats = true;

  @override
  void initState() {
    super.initState();
    _pulseController = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 1200),
    )..repeat(reverse: true);
    _connectStomp();
    RideRequestCenter.instance.incoming.addListener(_handleIncomingRequest);
    if (widget.profile.online) _startPositionUpdates();
    _fetchStats();
  }

  Future<void> _fetchStats() async {
    try {
      final stats = await _rideService.getDashboardStats();
      if (!mounted) return;
      setState(() {
        _stats = stats;
        _isLoadingStats = false;
      });
    } catch (_) {
      if (!mounted) return;
      setState(() => _isLoadingStats = false);
    }
  }

  @override
  void dispose() {
    _pulseController.dispose();
    RideRequestCenter.instance.incoming.removeListener(_handleIncomingRequest);
    _requestSub?.cancel();
    _positionStream?.cancel();
    _mapController?.dispose();
    super.dispose();
  }
  Future<void> _toggleOnline(bool goOnline) async {
    if (goOnline) {
      final result = await LocationPermissionHelper.requestAll();
      if (result != LocationPermissionResult.granted) {
        if (!mounted) return;
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(_permissionDeniedMessage(result)),
            backgroundColor: _DashboardColors.error,
          ),
        );
        return;
      }
      await LocationPermissionHelper.requestIgnoreBatteryOptimizations();
    }

    setState(() => _togglingOnline = true);
    try {
      final updated = goOnline
          ? await _riderService.goOnline()
          : await _riderService.goOffline();
      if (!mounted) return;
      widget.onProfileUpdated(updated);

      if (goOnline) {
        await BackgroundLocationService.start();
        _startPositionUpdates();
      } else {
        await BackgroundLocationService.stop();
        _stopPositionUpdates();
      }
    } on RiderServiceException catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(e.message), backgroundColor: _DashboardColors.error),
      );
    } finally {
      if (mounted) setState(() => _togglingOnline = false);
    }
  }

  String _permissionDeniedMessage(LocationPermissionResult result) {
    switch (result) {
      case LocationPermissionResult.serviceDisabled:
        return 'Please turn on device location to go online.';
      case LocationPermissionResult.foregroundOnlyDenied:
        return 'SafeRide needs "Allow all the time" location access to share your position during rides.';
      case LocationPermissionResult.deniedForever:
        return 'Location permission was permanently denied. Enable it in device settings to go online.';
      default:
        return 'Location permission is required to go online.';
    }
  }

  void _startPositionUpdates() {
    _positionStream?.cancel();
    _positionStream = Geolocator.getPositionStream(
      locationSettings: const LocationSettings(
        accuracy: LocationAccuracy.high,
        distanceFilter: 10,
      ),
    ).listen((position) {
      if (!mounted) return;
      final newPos = LatLng(position.latitude, position.longitude);
      setState(() => _currentPosition = newPos);
      _mapController?.animateCamera(CameraUpdate.newLatLng(newPos));
    });
  }

  void _stopPositionUpdates() {
    _positionStream?.cancel();
    _positionStream = null;
    setState(() => _currentPosition = null);
  }

  Future<void> _connectStomp() async {
    try {
      await StompService.instance.connect();
      _requestSub = StompService.instance.subscribe(
        '/topic/riders/${widget.profile.userId}/requests',
        (payload) {
          RideRequestCenter.instance.addRequest(RideRequestEvent.fromJson(payload));
        },
      );
    } catch (_) {
      // Non-fatal — dashboard still works without live requests;
      // rider just won't get push notifications for new rides.
    }
  }

  Future<void> _handleIncomingRequest() async {
    final event = RideRequestCenter.instance.incoming.value;
    if (event == null || !mounted) return;

    final accepted = await showRideRequestPopup(context, event);
    RideRequestCenter.instance.clearIncoming();
    if (!mounted) return;

    if (accepted) {
      try {
        final ride = await _rideService.acceptRide(event.rideId);
        if (!mounted) return;
        Navigator.of(context).push(
          MaterialPageRoute(builder: (_) => ActiveRideScreen(initialRide: ride)),
        );
      } on RideServiceException catch (e) {
        if (!mounted) return;
        ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.message)));
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final profile = widget.profile;

    return Container(
      color: _DashboardColors.surface,
      child: RefreshIndicator(
        color: _DashboardColors.primary,
        onRefresh: () async {
          try {
            await Future.wait([
              _riderService.getProfile().then((p) => widget.onProfileUpdated(p)),
              _fetchStats(),
            ]);
          } catch (_) {
            // Non-fatal — keep showing what we already have.
          }
        },
        child: ListView(
          padding: const EdgeInsets.fromLTRB(16, 12, 16, 24),
          children: [
            _buildTopBar(),
            const SizedBox(height: 20),
            _buildBentoGrid(profile),
            const SizedBox(height: 8),
            _buildStatusToggle(profile),
            const SizedBox(height: 24),
            _buildMapPlaceholder(),
          ],
        ),
      ),
    );
  }

  // ─── Top bar ─────────────────────────────────────────────────────────

  Widget _buildTopBar() {
    return Row(
      mainAxisAlignment: MainAxisAlignment.spaceBetween,
      children: [
        const Text(
          'Dashboard',
          style: TextStyle(
            fontSize: 24,
            fontWeight: FontWeight.bold,
            color: _DashboardColors.onSurface,
          ),
        ),
        ValueListenableBuilder<int>(
          valueListenable: RideRequestCenter.instance.count,
          builder: (context, count, _) {
            return Stack(
              clipBehavior: Clip.none,
              children: [
                Container(
                  decoration: const BoxDecoration(
                    color: _DashboardColors.surfaceContainerLowest,
                    shape: BoxShape.circle,
                  ),
                  child: IconButton(
                    icon: const Icon(Icons.notifications_outlined, color: _DashboardColors.primary),
                    onPressed: () => RideRequestCenter.instance.clear(),
                  ),
                ),
                if (count > 0)
                  Positioned(
                    right: 4,
                    top: 4,
                    child: Container(
                      padding: const EdgeInsets.all(4),
                      decoration: BoxDecoration(
                        color: _DashboardColors.secondaryContainer,
                        shape: BoxShape.circle,
                        border: Border.all(color: _DashboardColors.surfaceContainerLowest, width: 2),
                      ),
                      constraints: const BoxConstraints(minWidth: 18, minHeight: 18),
                      child: Text(
                        '$count',
                        textAlign: TextAlign.center,
                        style: const TextStyle(
                          color: _DashboardColors.onSecondaryContainer,
                          fontSize: 10,
                          fontWeight: FontWeight.bold,
                        ),
                      ),
                    ),
                  ),
              ],
            );
          },
        ),
      ],
    );
  }

  // ─── Bento grid: earnings (placeholder) + rating + total rides ────────

  Widget _buildBentoGrid(RiderProfile profile) {
    return Column(
      children: [
        _buildEarningsCard(),
        const SizedBox(height: 12),
        Row(
          children: [
            Expanded(child: _buildRatingCard(profile)),
            const SizedBox(width: 12),
            Expanded(child: _buildRidesCard(profile)),
          ],
        ),
      ],
    );
  }

  Widget _buildEarningsCard() {
    final earnings = _stats?.todayEarnings ?? 0.0;
    
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(20),
      decoration: BoxDecoration(
        color: _DashboardColors.surfaceContainerLowest,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: _DashboardColors.outlineVariant.withValues(alpha: 0.3)),
        boxShadow: [
          BoxShadow(
            color: _DashboardColors.primary.withValues(alpha: 0.06),
            blurRadius: 20,
            offset: const Offset(0, 4),
          ),
        ],
      ),
      child: Stack(
        children: [
          Positioned(
            right: -12,
            bottom: -12,
            child: Icon(
              Icons.motorcycle,
              size: 96,
              color: _DashboardColors.primary.withValues(alpha: 0.05),
            ),
          ),
          Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Text(
                    "TODAY'S EARNINGS",
                    style: TextStyle(
                      fontSize: 12,
                      fontWeight: FontWeight.w500,
                      letterSpacing: 0.6,
                      color: _DashboardColors.onSurfaceVariant,
                    ),
                  ),
                  Icon(Icons.payments, color: _DashboardColors.primary, size: 20),
                ],
              ),
              const SizedBox(height: 4),
              Row(
                crossAxisAlignment: CrossAxisAlignment.baseline,
                textBaseline: TextBaseline.alphabetic,
                children: [
                  const Text(
                    'ZMK ',
                    style: TextStyle(
                      fontSize: 20,
                      fontWeight: FontWeight.bold,
                      color: _DashboardColors.primary,
                    ),
                  ),
                  Text(
                    _isLoadingStats ? '—' : earnings.toStringAsFixed(2),
                    style: const TextStyle(
                      fontSize: 32,
                      fontWeight: FontWeight.bold,
                      color: _DashboardColors.primary,
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 8),
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                decoration: BoxDecoration(
                  color: _DashboardColors.surfaceContainer,
                  borderRadius: BorderRadius.circular(20),
                ),
                child: Text(
                  _isLoadingStats ? 'Updating...' : 'Completed rides',
                  style: const TextStyle(
                    fontSize: 12,
                    color: _DashboardColors.onSurfaceVariant,
                    fontWeight: FontWeight.w500,
                  ),
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }

  Widget _buildRatingCard(RiderProfile profile) {
    final hasRating = profile.averageRating != null && profile.totalRides > 0;
    final ratingValue = hasRating ? profile.averageRating! : 0.0;
    final displayValue = hasRating ? ratingValue.toStringAsFixed(1) : 'New';

    return _BentoTile(
      label: 'Driver Rating',
      valueWidget: Row(
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.center,
        children: [
          Text(
            displayValue,
            style: const TextStyle(
              fontSize: 18,
              fontWeight: FontWeight.w600,
              color: _DashboardColors.onSurface,
            ),
          ),
          const SizedBox(width: 4),
          const Icon(Icons.star, color: _DashboardColors.secondaryContainer, size: 18),
        ],
      ),
      progress: hasRating ? (ratingValue / 5.0).clamp(0.0, 1.0) : 0.0,
      progressColor: _DashboardColors.secondaryContainer,
    );
  }

  Widget _buildRidesCard(RiderProfile profile) {
    final count = _stats?.totalRides ?? profile.totalRides;

    return _BentoTile(
      label: 'Total Rides',
      valueWidget: Row(
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.center,
        children: [
          Text(
            _isLoadingStats ? '—' : '$count',
            style: const TextStyle(
              fontSize: 18,
              fontWeight: FontWeight.w600,
              color: _DashboardColors.onSurface,
            ),
          ),
          const SizedBox(width: 4),
          const Icon(Icons.motorcycle, color: _DashboardColors.primary, size: 18),
        ],
      ),
      progress: null, // no natural "out of X" ceiling for a running count
      progressColor: _DashboardColors.primary,
    );
  }

  // ─── Central status toggle ──────────────────────────────────────────

  Widget _buildStatusToggle(RiderProfile profile) {
    final isOnline = profile.online;

    return Column(
      children: [
        const SizedBox(height: 16),
        Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 280),
            child: Container(
              padding: const EdgeInsets.all(6),
              decoration: BoxDecoration(
                color: _DashboardColors.surfaceContainerLowest,
                borderRadius: BorderRadius.circular(999),
                border: Border.all(color: _DashboardColors.outlineVariant),
                boxShadow: isOnline
                    ? [
                  BoxShadow(
                    color: _DashboardColors.primary.withValues(alpha: 0.35),
                    blurRadius: 20,
                    spreadRadius: 1,
                  ),
                ]
                    : null,
              ),
              child: Material(
                color: Colors.transparent,
                child: InkWell(
                  borderRadius: BorderRadius.circular(999),
                  onTap: _togglingOnline ? null : () => _toggleOnline(!isOnline),
                  child: Container(
                    height: 64,
                    padding: const EdgeInsets.symmetric(horizontal: 20),
                    decoration: BoxDecoration(
                      color: isOnline ? _DashboardColors.primary : _DashboardColors.onSurfaceVariant,
                      borderRadius: BorderRadius.circular(999),
                    ),
                    child: Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        Text(
                          isOnline ? "You're Online" : "You're Offline",
                          style: const TextStyle(
                            fontSize: 18,
                            fontWeight: FontWeight.w600,
                            color: Colors.white,
                          ),
                        ),
                        _togglingOnline
                            ? const SizedBox(
                          width: 20,
                          height: 20,
                          child: CircularProgressIndicator(
                            strokeWidth: 2.5,
                            valueColor: AlwaysStoppedAnimation(Colors.white),
                          ),
                        )
                            : Row(
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            if (isOnline) ...[
                              FadeTransition(
                                opacity: Tween(begin: 0.3, end: 1.0).animate(_pulseController),
                                child: Container(
                                  width: 10,
                                  height: 10,
                                  decoration: const BoxDecoration(
                                    color: _DashboardColors.onPrimaryContainer,
                                    shape: BoxShape.circle,
                                  ),
                                ),
                              ),
                              const SizedBox(width: 8),
                            ],
                            Icon(
                              isOnline ? Icons.bolt : Icons.power_settings_new,
                              color: Colors.white,
                              size: 20,
                            ),
                          ],
                        ),
                      ],
                    ),
                  ),
                ),
              ),
            ),
          ),
        ),
        const SizedBox(height: 12),
        Text(
          isOnline
              ? 'Accepting rides — stay near busy areas'
              : 'Go online to start receiving ride requests',
          textAlign: TextAlign.center,
          style: const TextStyle(fontSize: 13, color: _DashboardColors.onSurfaceVariant),
        ),
      ],
    );
  }

  // ─── Map Section ───────────────────────────────────────────────────

  Widget _buildMapPlaceholder() {
    if (!widget.profile.online || _currentPosition == null) {
      return Container(
        width: double.infinity,
        decoration: BoxDecoration(
          color: _DashboardColors.surfaceContainerLowest,
          borderRadius: BorderRadius.circular(16),
          border: Border.all(color: _DashboardColors.outlineVariant.withValues(alpha: 0.3)),
        ),
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Column(
            children: [
              Container(
                width: 56,
                height: 56,
                decoration: BoxDecoration(
                  color: _DashboardColors.primaryContainer.withValues(alpha: 0.12),
                  shape: BoxShape.circle,
                ),
                child: const Icon(Icons.map_outlined, color: _DashboardColors.primary, size: 28),
              ),
              const SizedBox(height: 12),
              Text(
                !widget.profile.online ? 'Go online to see your location' : 'Fetching your location...',
                style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w600, color: _DashboardColors.onSurface),
              ),
              const SizedBox(height: 4),
              Text(
                !widget.profile.online
                    ? 'The map is only active while you are available for rides.'
                    : 'Ensuring GPS accuracy for ride matching.',
                textAlign: TextAlign.center,
                style: const TextStyle(fontSize: 12, color: _DashboardColors.onSurfaceVariant),
              ),
            ],
          ),
        ),
      );
    }

    return Container(
      height: 260,
      width: double.infinity,
      decoration: BoxDecoration(
        color: _DashboardColors.surfaceContainerLowest,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: _DashboardColors.outlineVariant.withValues(alpha: 0.3)),
      ),
      clipBehavior: Clip.antiAlias,
      child: GoogleMap(
        initialCameraPosition: CameraPosition(
          target: _currentPosition!,
          zoom: 15,
        ),
        onMapCreated: (controller) => _mapController = controller,
        myLocationEnabled: true,
        myLocationButtonEnabled: false,
        zoomControlsEnabled: false,
        markers: {
          Marker(
            markerId: const MarkerId('current_rider'),
            position: _currentPosition!,
            icon: BitmapDescriptor.defaultMarkerWithHue(BitmapDescriptor.hueAzure),
            infoWindow: const InfoWindow(title: 'You'),
          ),
        },
      ),
    );
  }
}

class _BentoTile extends StatelessWidget {
  final String label;
  final Widget valueWidget;
  final double? progress;
  final Color progressColor;

  const _BentoTile({
    required this.label,
    required this.valueWidget,
    required this.progress,
    required this.progressColor,
  });

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: _DashboardColors.surfaceContainerLowest,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: _DashboardColors.outlineVariant.withValues(alpha: 0.3)),
        boxShadow: [
          BoxShadow(
            color: _DashboardColors.primary.withValues(alpha: 0.06),
            blurRadius: 20,
            offset: const Offset(0, 4),
          ),
        ],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.center,
        children: [
          Text(
            label,
            textAlign: TextAlign.center,
            style: const TextStyle(fontSize: 12, color: _DashboardColors.onSurfaceVariant),
          ),
          const SizedBox(height: 8),
          valueWidget,
          if (progress != null) ...[
            const SizedBox(height: 10),
            ClipRRect(
              borderRadius: BorderRadius.circular(4),
              child: LinearProgressIndicator(
                value: progress,
                minHeight: 4,
                backgroundColor: _DashboardColors.surfaceContainer,
                valueColor: AlwaysStoppedAnimation(progressColor),
              ),
            ),
          ],
        ],
      ),
    );
  }
}