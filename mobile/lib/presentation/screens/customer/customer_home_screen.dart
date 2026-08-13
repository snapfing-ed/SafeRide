import "dart:async";
import "package:flutter/material.dart";
import "package:google_maps_flutter/google_maps_flutter.dart";
import "../../../core/theme/app_theme.dart";
import "../../../data/models/nearby_rider.dart";
import "../../../data/models/picked_location.dart";
import "../../../data/services/customer_location_service.dart";
import "../../../data/services/nearby_riders_service.dart";
import "../../widgets/map_controls.dart";
import "location_picker_screen.dart";
import "rider_selection_screen.dart";

class CustomerHomeScreen extends StatefulWidget {
  final NearbyRidersService? nearbyRidersService;
  final CustomerLocationService? locationService;

  const CustomerHomeScreen({
    super.key,
    this.nearbyRidersService,
    this.locationService,
  });

  @override
  State<CustomerHomeScreen> createState() => _CustomerHomeScreenState();
}

class _CustomerHomeScreenState extends State<CustomerHomeScreen> {
  late final NearbyRidersService _nearbyRidersService;
  late final CustomerLocationService _locationService;

  GoogleMapController? _mapController;
  Timer? _refreshTimer;

  LatLng? _currentPosition;
  Set<Marker> _riderMarkers = {};
  bool _isLoading = true;
  String? _errorMessage;

  static const _refreshInterval = Duration(seconds: 10);

  @override
  void initState() {
    super.initState();
    _nearbyRidersService = widget.nearbyRidersService ?? NearbyRidersService();
    _locationService = widget.locationService ?? CustomerLocationService();
    _initialize();
  }

  @override
  void dispose() {
    _refreshTimer?.cancel();
    _mapController?.dispose();
    super.dispose();
  }

  Future<void> _initialize() async {
    try {
      final position = await _locationService.getCurrentPosition();
      if (!mounted) return;
      setState(() {
        _currentPosition = LatLng(position.latitude, position.longitude);
        _isLoading = false;
      });
      await _refreshNearbyRiders();
      _refreshTimer = Timer.periodic(_refreshInterval, (_) => _refreshNearbyRiders());
    } on LocationException catch (e) {
      if (!mounted) return;
      setState(() {
        _errorMessage = e.message;
        _isLoading = false;
      });
    }
  }

  Future<void> _refreshNearbyRiders() async {
    if (_currentPosition == null) return;
    try {
      final riders = await _nearbyRidersService.fetchNearbyRiders(
        lat: _currentPosition!.latitude,
        lng: _currentPosition!.longitude,
      );
      if (!mounted) return;
      setState(() {
        _riderMarkers = riders.map(_markerFromRider).toSet();
      });
    } on NearbyRidersException catch (_) {
      // Silent on background refresh -- see original comment.
    }
  }

  Marker _markerFromRider(NearbyRider rider) {
    return Marker(
      markerId: MarkerId(rider.riderId),
      position: LatLng(rider.latitude, rider.longitude),
      icon: BitmapDescriptor.defaultMarkerWithHue(BitmapDescriptor.hueGreen),
      infoWindow: InfoWindow(
        title: rider.fullName,
        snippet: rider.averageRating != null
            ? "${rider.averageRating!.toStringAsFixed(1)} star -- ${rider.distanceKm.toStringAsFixed(1)} km away"
            : "${rider.distanceKm.toStringAsFixed(1)} km away",
      ),
    );
  }

  Future<void> _openLocationPicker() async {
    if (_currentPosition == null) return;
    final picked = await Navigator.of(context).push<PickedLocation>(
      MaterialPageRoute(builder: (_) => LocationPickerScreen(initialPosition: _currentPosition!, title: "Where to?")),
    );
    if (picked == null || !mounted) return;

    Navigator.of(context).push(
      MaterialPageRoute(
        builder: (_) => RiderSelectionScreen(
          pickupLatitude: _currentPosition!.latitude,
          pickupLongitude: _currentPosition!.longitude,
          dropoff: picked,
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    if (_isLoading) {
      return const Scaffold(
        body: Center(child: CircularProgressIndicator(color: AppColors.primary)),
      );
    }

    if (_errorMessage != null) {
      return Scaffold(
        body: Center(
          child: Padding(
            padding: const EdgeInsets.all(24),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                const Icon(Icons.location_off, size: 48, color: AppColors.error),
                const SizedBox(height: 16),
                Text(
                  _errorMessage!,
                  textAlign: TextAlign.center,
                  style: const TextStyle(color: AppColors.onSurfaceVariant),
                ),
                const SizedBox(height: 16),
                ElevatedButton(
                  onPressed: () {
                    setState(() => _isLoading = true);
                    _initialize();
                  },
                  child: const Text("Try Again"),
                ),
              ],
            ),
          ),
        ),
      );
    }

    return Scaffold(
      body: Stack(
        children: [
          GoogleMap(
            initialCameraPosition: CameraPosition(
              target: _currentPosition!,
              zoom: 15,
            ),
            myLocationEnabled: true,
            myLocationButtonEnabled: false,
            zoomControlsEnabled: false,
            markers: _riderMarkers,
            onMapCreated: (controller) => _mapController = controller,
          ),
          SafeArea(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: GestureDetector(
                onTap: _openLocationPicker,
                child: Container(
                  padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
                  decoration: BoxDecoration(
                    color: Colors.white,
                    borderRadius: BorderRadius.circular(12),
                    boxShadow: [
                      BoxShadow(
                        color: Colors.black.withValues(alpha: 0.06),
                        blurRadius: 20,
                        offset: const Offset(0, 4),
                      ),
                    ],
                  ),
                  child: const Row(
                    children: [
                      Icon(Icons.search, color: AppColors.primary),
                      SizedBox(width: 12),
                      Expanded(
                        child: Text(
                          "Where to?",
                          style: TextStyle(color: AppColors.onSurfaceVariant),
                        ),
                      ),
                    ],
                  ),
                ),
              ),
            ),
          ),
          Positioned(
            right: 16,
            bottom: 32,
            child: SafeArea(
              child: MapControls(
                controller: _mapController,
                onLocatePressed: () {
                  if (_currentPosition != null) {
                    _mapController?.animateCamera(CameraUpdate.newLatLng(_currentPosition!));
                  }
                },
              ),
            ),
          ),
        ],
      ),
    );
  }
}
