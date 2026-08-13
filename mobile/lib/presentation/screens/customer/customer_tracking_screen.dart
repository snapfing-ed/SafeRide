import "dart:async";
import "package:flutter/material.dart";
import "package:google_maps_flutter/google_maps_flutter.dart";
import "package:url_launcher/url_launcher.dart";
import "../../../core/theme/app_theme.dart";
import "../../../data/models/ride.dart";
import "../../../data/models/eta_result.dart";
import "../../../data/services/places_service.dart";
import "../../../data/services/stomp_service.dart";
import "ride_summary_screen.dart";
import "../../widgets/map_controls.dart";

/// Week 14 Day 1-2: live tracking for the customer. Mirrors the rider-side
/// ActiveRideScreen's STOMP pattern (/topic/rides/{id}/status) and adds a
/// second subscription for live position (/topic/rides/{id}/location,
/// only active while the rider has an active ride -- see LocationService
/// on the backend). ETA is real Distance Matrix driving time, refreshed
/// whenever a new rider position arrives, not on a separate timer --
/// avoids redundant API calls between position updates.
class CustomerTrackingScreen extends StatefulWidget {
  final Ride initialRide;
  final PlacesService? placesService;

  const CustomerTrackingScreen({
    super.key,
    required this.initialRide,
    this.placesService,
  });

  @override
  State<CustomerTrackingScreen> createState() => _CustomerTrackingScreenState();
}

class _CustomerTrackingScreenState extends State<CustomerTrackingScreen> {
  late final PlacesService _placesService;
  late Ride _ride;
  StompSubscription? _statusSub;
  StompSubscription? _locationSub;

  GoogleMapController? _mapController;
  LatLng? _riderPosition;
  EtaResult? _eta;
  bool _cancelled = false;

  static const _pickupPin = BitmapDescriptor.hueGreen;
  static const _dropoffPin = BitmapDescriptor.hueOrange;
  static const _riderPin = BitmapDescriptor.hueAzure;

  @override
  void initState() {
    super.initState();
    _placesService = widget.placesService ?? PlacesService();
    _ride = widget.initialRide;
    StompService.instance.connect();
    _statusSub = StompService.instance.subscribe(
      "/topic/rides/${_ride.id}/status",
      _onStatusUpdate,
    );
    _locationSub = StompService.instance.subscribe(
      "/topic/rides/${_ride.id}/location",
      _onLocationUpdate,
    );
  }

  @override
  void dispose() {
    _statusSub?.cancel();
    _locationSub?.cancel();
    _mapController?.dispose();
    super.dispose();
  }

  void _onStatusUpdate(Map<String, dynamic> payload) {
    if (!mounted) return;
    final updated = Ride.fromJson(payload);
    setState(() => _ride = updated);
    if (updated.status == RideStatus.CANCELLED) {
      setState(() => _cancelled = true);
    } else if (updated.status == RideStatus.COMPLETED) {
      Navigator.of(context).pushReplacement(
        MaterialPageRoute(builder: (_) => RideSummaryScreen(completedRide: updated)),
      );
    }
  }

  void _onLocationUpdate(Map<String, dynamic> payload) {
    if (!mounted) return;
    final lat = (payload["latitude"] as num).toDouble();
    final lng = (payload["longitude"] as num).toDouble();
    final position = LatLng(lat, lng);
    setState(() => _riderPosition = position);
    _refreshEta(position);
  }

  /// ETA/route target switches once the trip is underway: before pickup,
  /// the customer wants to know when the rider arrives at THEM (pickup
  /// point); after pickup, they want to know when they''ll arrive at

  double get _etaTargetLat => _ride.status == RideStatus.IN_PROGRESS && _ride.dropoffLatitude != null
      ? _ride.dropoffLatitude!
      : _ride.pickupLatitude;

  double get _etaTargetLng => _ride.status == RideStatus.IN_PROGRESS && _ride.dropoffLongitude != null
      ? _ride.dropoffLongitude!
      : _ride.pickupLongitude;

  Future<void> _refreshEta(LatLng riderPosition) async {
    try {
      final result = await _placesService.eta(
        originLat: riderPosition.latitude,
        originLng: riderPosition.longitude,
        destLat: _etaTargetLat,
        destLng: _etaTargetLng,
      );
      if (!mounted) return;
      setState(() => _eta = result);
    } on PlacesServiceException catch (_) {
      // Silent -- ETA is supplementary, don't interrupt tracking over it.
    }
  }

  Future<void> _callRider() async {
    final phone = _ride.riderPhoneNumber;
    if (phone == null || phone.isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text("Rider's phone number isn't available.")),
      );
      return;
    }
    final uri = Uri(scheme: "tel", path: phone);
    if (await canLaunchUrl(uri)) {
      await launchUrl(uri);
    } else if (mounted) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text("Could not open the phone dialer.")),
      );
    }
  }

  Set<Marker> _buildMarkers() {
    final markers = <Marker>{
      Marker(
        markerId: const MarkerId("pickup"),
        position: LatLng(_ride.pickupLatitude, _ride.pickupLongitude),
        icon: BitmapDescriptor.defaultMarkerWithHue(_pickupPin),
        infoWindow: const InfoWindow(title: "Pickup"),
      ),
    };
    if (_ride.dropoffLatitude != null && _ride.dropoffLongitude != null) {
      markers.add(Marker(
        markerId: const MarkerId("dropoff"),
        position: LatLng(_ride.dropoffLatitude!, _ride.dropoffLongitude!),
        icon: BitmapDescriptor.defaultMarkerWithHue(_dropoffPin),
        infoWindow: const InfoWindow(title: "Dropoff"),
      ));
    }
    if (_riderPosition != null) {
      markers.add(Marker(
        markerId: const MarkerId("rider"),
        position: _riderPosition!,
        icon: BitmapDescriptor.defaultMarkerWithHue(_riderPin),
        infoWindow: InfoWindow(title: _ride.riderName ?? "Your rider"),
      ));
    }
    return markers;
  }

  Set<Polyline> _buildPolylines() {
    if (_riderPosition == null) return {};
    return {
      Polyline(
        polylineId: const PolylineId("rider_to_target"),
        points: [_riderPosition!, LatLng(_etaTargetLat, _etaTargetLng)],
        color: AppColors.primary,
        width: 4,
        patterns: [PatternItem.dash(12), PatternItem.gap(8)],
      ),
    };
  }

  @override
  Widget build(BuildContext context) {
    if (_cancelled) {
      return Scaffold(
        backgroundColor: Colors.white,
        body: SafeArea(
          child: Center(
            child: Padding(
              padding: const EdgeInsets.all(24),
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  const Icon(Icons.cancel_outlined, size: 56, color: AppColors.error),
                  const SizedBox(height: 16),
                  const Text("This ride was cancelled", style: TextStyle(fontSize: 20, fontWeight: FontWeight.bold)),
                  const SizedBox(height: 24),
                  ElevatedButton(
                    onPressed: () => Navigator.of(context).popUntil((route) => route.isFirst),
                    style: ElevatedButton.styleFrom(backgroundColor: AppColors.primary, foregroundColor: Colors.white),
                    child: const Text("Back to Home"),
                  ),
                ],
              ),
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
              target: LatLng(_ride.pickupLatitude, _ride.pickupLongitude),
              zoom: 14,
            ),
            markers: _buildMarkers(),
            polylines: _buildPolylines(),
            myLocationEnabled: true,
            myLocationButtonEnabled: false,
            zoomControlsEnabled: false,
            onMapCreated: (controller) => _mapController = controller,
          ),
          SafeArea(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Row(
                children: [
                  Material(
                    color: Colors.white,
                    shape: const CircleBorder(),
                    elevation: 3,
                    child: InkWell(
                      customBorder: const CircleBorder(),
                      onTap: () => Navigator.of(context).maybePop(),
                      child: const Padding(
                        padding: EdgeInsets.all(10),
                        child: Icon(Icons.arrow_back, color: AppColors.primary),
                      ),
                    ),
                  ),
                ],
              ),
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
          Positioned(
            left: 0, right: 0, bottom: 0,
            child: SafeArea(
              child: Container(
                margin: const EdgeInsets.all(16),
                padding: const EdgeInsets.all(16),
                decoration: BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.circular(20),
                  boxShadow: [BoxShadow(color: Colors.black.withValues(alpha: 0.1), blurRadius: 20)],
                ),
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    Row(
                      children: [
                        const CircleAvatar(
                          backgroundColor: AppColors.primaryContainer,
                          child: Icon(Icons.person, color: AppColors.onPrimaryContainer),
                        ),
                        const SizedBox(width: 12),
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(
                                _ride.riderName ?? "Your rider",
                                style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 16),
                              ),
                              Text(
                                _ride.status == RideStatus.ACCEPTED
                                    ? "Heading to pickup"
                                    : _ride.status == RideStatus.IN_PROGRESS
                                        ? "Trip in progress"
                                        : "Connecting...",
                                style: const TextStyle(color: AppColors.onSurfaceVariant, fontSize: 13),
                              ),
                            ],
                          ),
                        ),
                        if (_eta != null)
                          Column(
                            crossAxisAlignment: CrossAxisAlignment.end,
                            children: [
                              Text(_eta!.durationText, style: const TextStyle(fontWeight: FontWeight.bold, color: AppColors.primary)),
                              Text(_eta!.distanceText, style: const TextStyle(fontSize: 12, color: AppColors.onSurfaceVariant)),
                            ],
                          ),
                      ],
                    ),
                    const SizedBox(height: 16),
                    SizedBox(
                      height: 48,
                      child: ElevatedButton.icon(
                        onPressed: _callRider,
                        icon: const Icon(Icons.call),
                        label: const Text("Call Rider"),
                        style: ElevatedButton.styleFrom(
                          backgroundColor: AppColors.primary,
                          foregroundColor: Colors.white,
                          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(24)),
                        ),
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}
