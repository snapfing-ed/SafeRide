import "package:flutter/material.dart";
import "../../../core/theme/app_theme.dart";
import "../../../data/models/fare_estimate.dart";
import "../../../data/models/nearby_rider.dart";
import "../../../data/models/picked_location.dart";
import "../../../data/services/nearby_riders_service.dart";
import "../../../data/services/ride_service.dart";
import "waiting_for_rider_screen.dart";
import "customer_tracking_screen.dart";

/// Day 3-4 booking flow: shows nearby riders for the given pickup point,
/// lets the customer pick one, and confirms the ride via
/// RideService.createRide(riderId: selected) -- which the backend routes
/// to that specific rider only, per notifyTargetedRider(). Also shows an
/// upfront fare estimate (uniform platform rate, not rider-specific --
/// see RideService.estimateFare() javadoc on the backend) fetched once
/// pickup/dropoff are both known, before any rider is selected.
class RiderSelectionScreen extends StatefulWidget {
  final double pickupLatitude;
  final double pickupLongitude;
  final PickedLocation dropoff;
  final NearbyRidersService? nearbyRidersService;
  final RideService? rideService;

  const RiderSelectionScreen({
    super.key,
    required this.pickupLatitude,
    required this.pickupLongitude,
    required this.dropoff,
    this.nearbyRidersService,
    this.rideService,
  });

  @override
  State<RiderSelectionScreen> createState() => _RiderSelectionScreenState();
}

class _RiderSelectionScreenState extends State<RiderSelectionScreen> {
  late final NearbyRidersService _nearbyRidersService;
  late final RideService _rideService;

  List<NearbyRider> _riders = [];
  String? _selectedRiderId;
  bool _isLoading = true;
  bool _isBooking = false;
  String? _errorMessage;

  FareEstimate? _fareEstimate;
  bool _isLoadingFare = true;

  @override
  void initState() {
    super.initState();
    _nearbyRidersService = widget.nearbyRidersService ?? NearbyRidersService();
    _rideService = widget.rideService ?? RideService();
    _loadRiders();
    _loadFareEstimate();
  }

  Future<void> _loadRiders() async {
    setState(() {
      _isLoading = true;
      _errorMessage = null;
    });
    try {
      final riders = await _nearbyRidersService.fetchNearbyRiders(
        lat: widget.pickupLatitude,
        lng: widget.pickupLongitude,
      );
      if (!mounted) return;
      setState(() {
        _riders = riders;
        _isLoading = false;
      });
    } on NearbyRidersException catch (e) {
      if (!mounted) return;
      setState(() {
        _errorMessage = e.message;
        _isLoading = false;
      });
    }
  }

  Future<void> _loadFareEstimate() async {
    setState(() => _isLoadingFare = true);
    try {
      final estimate = await _rideService.estimateFare(
        pickupLatitude: widget.pickupLatitude,
        pickupLongitude: widget.pickupLongitude,
        dropoffLatitude: widget.dropoff.latitude,
        dropoffLongitude: widget.dropoff.longitude,
      );
      if (!mounted) return;
      setState(() {
        _fareEstimate = estimate;
        _isLoadingFare = false;
      });
    } on RideServiceException catch (_) {
      // Fare estimate is supplementary -- don't block booking over it,
      // just fall back to showing no estimate.
      if (!mounted) return;
      setState(() => _isLoadingFare = false);
    }
  }

  Future<void> _confirmBooking() async {
    if (_selectedRiderId == null) return;
    setState(() {
      _isBooking = true;
      _errorMessage = null;
    });
    try {
      final ride = await _rideService.createRide(
        pickupLatitude: widget.pickupLatitude,
        pickupLongitude: widget.pickupLongitude,
        dropoffLatitude: widget.dropoff.latitude,
        dropoffLongitude: widget.dropoff.longitude,
        dropoffAddress: widget.dropoff.address,
        riderId: _selectedRiderId,
      );
      if (!mounted) return;
      Navigator.of(context).push(
        MaterialPageRoute(
          builder: (_) => WaitingForRiderScreen(
            initialRide: ride,
            onAccepted: (acceptedRide) {
              if (!mounted) return;
              Navigator.of(context).pushReplacement(
                MaterialPageRoute(
                  builder: (_) => CustomerTrackingScreen(initialRide: acceptedRide),
                ),
              );
            },
          ),
        ),
      );
    } on RideServiceException catch (e) {
      if (!mounted) return;
      setState(() {
        _isBooking = false;
        _errorMessage = e.message;
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: Colors.white,
      appBar: AppBar(
        backgroundColor: Colors.white,
        elevation: 0,
        iconTheme: const IconThemeData(color: AppColors.primary),
        title: const Text(
          "Available Riders",
          style: TextStyle(color: AppColors.primary, fontWeight: FontWeight.bold),
        ),
      ),
      body: SafeArea(
        child: Column(
          children: [
            Padding(
              padding: const EdgeInsets.all(16),
              child: Container(
                padding: const EdgeInsets.all(16),
                decoration: BoxDecoration(
                  color: AppColors.surfaceContainerLow,
                  borderRadius: BorderRadius.circular(12),
                ),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    Row(
                      children: [
                        Column(
                          children: [
                            Container(
                              width: 10,
                              height: 10,
                              decoration: const BoxDecoration(color: AppColors.primary, shape: BoxShape.circle),
                            ),
                            Container(width: 2, height: 24, color: AppColors.outlineVariant),
                            Container(
                              width: 10,
                              height: 10,
                              decoration: const BoxDecoration(color: AppColors.outline, shape: BoxShape.rectangle),
                            ),
                          ],
                        ),
                        const SizedBox(width: 12),
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              const Text("Pickup", style: TextStyle(fontSize: 11, color: AppColors.onSurfaceVariant, letterSpacing: 0.5)),
                              const Text("Your current location", style: TextStyle(fontWeight: FontWeight.w600)),
                              const SizedBox(height: 8),
                              const Text("Dropoff", style: TextStyle(fontSize: 11, color: AppColors.onSurfaceVariant, letterSpacing: 0.5)),
                              Text(widget.dropoff.address, style: const TextStyle(fontWeight: FontWeight.w600)),
                            ],
                          ),
                        ),
                      ],
                    ),
                    const Divider(height: 24),
                    _buildFareRow(),
                  ],
                ),
              ),
            ),
            if (_errorMessage != null)
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 16),
                child: Text(_errorMessage!, style: const TextStyle(color: AppColors.error)),
              ),
            Expanded(
              child: _isLoading
                  ? const Center(child: CircularProgressIndicator(color: AppColors.primary))
                  : _riders.isEmpty
                      ? Center(
                          child: Padding(
                            padding: const EdgeInsets.all(24),
                            child: Column(
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                const Icon(Icons.motorcycle, size: 48, color: AppColors.onSurfaceVariant),
                                const SizedBox(height: 12),
                                const Text("No riders nearby right now.", style: TextStyle(color: AppColors.onSurfaceVariant)),
                                const SizedBox(height: 12),
                                ElevatedButton(onPressed: _loadRiders, child: const Text("Retry")),
                              ],
                            ),
                          ),
                        )
                      : ListView.builder(
                          padding: const EdgeInsets.symmetric(horizontal: 16),
                          itemCount: _riders.length,
                          itemBuilder: (context, index) {
                            final rider = _riders[index];
                            final selected = rider.riderId == _selectedRiderId;
                            return Card(
                              margin: const EdgeInsets.only(bottom: 12),
                              shape: RoundedRectangleBorder(
                                borderRadius: BorderRadius.circular(12),
                                side: BorderSide(
                                  color: selected ? AppColors.primary : AppColors.outlineVariant,
                                  width: selected ? 2 : 1,
                                ),
                              ),
                              color: selected ? AppColors.surfaceContainerLow : Colors.white,
                              child: ListTile(
                                onTap: () => setState(() => _selectedRiderId = rider.riderId),
                                leading: const CircleAvatar(
                                  backgroundColor: AppColors.primaryContainer,
                                  child: Icon(Icons.person, color: AppColors.onPrimaryContainer),
                                ),
                                title: Text(rider.fullName, style: const TextStyle(fontWeight: FontWeight.bold)),
                                subtitle: Text("${rider.distanceKm.toStringAsFixed(1)} km away"),
                                trailing: rider.averageRating != null
                                    ? Row(
                                        mainAxisSize: MainAxisSize.min,
                                        children: [
                                          const Icon(Icons.star, size: 16, color: Colors.amber),
                                          const SizedBox(width: 2),
                                          Text(rider.averageRating!.toStringAsFixed(1)),
                                        ],
                                      )
                                    : null,
                              ),
                            );
                          },
                        ),
            ),
          ],
        ),
      ),
      bottomNavigationBar: SafeArea(
        child: Padding(
          padding: const EdgeInsets.all(16),
          child: SizedBox(
            width: double.infinity,
            height: 52,
            child: ElevatedButton(
              onPressed: (_selectedRiderId == null || _isBooking) ? null : _confirmBooking,
              style: ElevatedButton.styleFrom(
                backgroundColor: AppColors.primary,
                foregroundColor: Colors.white,
                shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(26)),
              ),
              child: _isBooking
                  ? const SizedBox(
                      width: 20, height: 20,
                      child: CircularProgressIndicator(strokeWidth: 2, color: Colors.white),
                    )
                  : const Text("Confirm Booking", style: TextStyle(fontWeight: FontWeight.bold)),
            ),
          ),
        ),
      ),
    );
  }

  Widget _buildFareRow() {
    if (_isLoadingFare) {
      return const Row(
        children: [
          SizedBox(
            width: 14, height: 14,
            child: CircularProgressIndicator(strokeWidth: 2, color: AppColors.primary),
          ),
          SizedBox(width: 8),
          Text("Estimating fare...", style: TextStyle(color: AppColors.onSurfaceVariant, fontSize: 13)),
        ],
      );
    }
    if (_fareEstimate == null) {
      // Estimate failed to load -- honesty rule: no fabricated fallback
      // number, just omit the row rather than show a fake price.
      return const SizedBox.shrink();
    }
    return Row(
      mainAxisAlignment: MainAxisAlignment.spaceBetween,
      children: [
        Row(
          children: [
            const Icon(Icons.payments_outlined, size: 18, color: AppColors.primary),
            const SizedBox(width: 8),
            const Text("Estimated Fare", style: TextStyle(fontSize: 13, color: AppColors.onSurfaceVariant)),
          ],
        ),
        Text(
          "K ${_fareEstimate!.estimatedFare.toStringAsFixed(2)}",
          style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold, color: AppColors.primary),
        ),
      ],
    );
  }
}
