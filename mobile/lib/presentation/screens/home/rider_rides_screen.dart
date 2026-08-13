import 'package:flutter/material.dart';
import '../../../core/theme/app_theme.dart';
import '../../../data/models/ride.dart';
import '../../../data/services/ride_service.dart';
import '../rider/active_ride_screen.dart';
import '../customer/trip_details_screen.dart';

class RiderRidesScreen extends StatefulWidget {
  const RiderRidesScreen({super.key});

  @override
  State<RiderRidesScreen> createState() => _RiderRidesScreenState();
}

class _RiderRidesScreenState extends State<RiderRidesScreen> {
  final _rideService = RideService();

  List<Ride> _activeRides = [];
  final List<Ride> _history = [];
  int _page = 0;
  bool _isLastPage = false;
  bool _isLoading = true;
  bool _isLoadingMore = false;
  String? _loadError;

  static const _pageSize = 10;

  @override
  void initState() {
    super.initState();
    _loadAll();
  }

  Future<void> _loadAll() async {
    setState(() {
      _isLoading = true;
      _loadError = null;
    });
    try {
      final results = await Future.wait([
        _rideService.getActiveRides(),
        _rideService.getHistory(page: 0, size: _pageSize),
      ]);

      if (!mounted) return;
      setState(() {
        _activeRides = results[0] as List<Ride>;
        final historyPage = results[1] as RideHistoryPage;
        _history
          ..clear()
          ..addAll(historyPage.rides);
        _page = 0;
        _isLastPage = historyPage.isLast;
        _isLoading = false;
      });
    } on RideServiceException catch (e) {
      if (!mounted) return;
      setState(() {
        _loadError = e.message;
        _isLoading = false;
      });
    } catch (_) {
      if (!mounted) return;
      setState(() {
        _loadError = 'Failed to load rides. Please try again.';
        _isLoading = false;
      });
    }
  }

  Future<void> _loadMore() async {
    if (_isLoadingMore || _isLastPage) return;
    setState(() => _isLoadingMore = true);
    try {
      final nextPage = _page + 1;
      final page = await _rideService.getHistory(page: nextPage, size: _pageSize);
      if (!mounted) return;
      setState(() {
        _history.addAll(page.rides);
        _page = nextPage;
        _isLastPage = page.isLast;
        _isLoadingMore = false;
      });
    } on RideServiceException catch (e) {
      if (!mounted) return;
      setState(() => _isLoadingMore = false);
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(e.message), backgroundColor: AppColors.error),
      );
    }
  }

  @override
  Widget build(BuildContext context) {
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
            TextButton(onPressed: _loadAll, child: const Text('Retry')),
          ],
        ),
      );
    }

    return RefreshIndicator(
      onRefresh: _loadAll,
      color: AppColors.primary,
      child: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          if (_activeRides.isNotEmpty) ...[
            _sectionHeader('Active Rides'),
            for (final ride in _activeRides)
              _RideCard(
                ride: ride,
                isActive: true,
                onTap: () async {
                  await Navigator.of(context).push(
                    MaterialPageRoute(builder: (_) => ActiveRideScreen(initialRide: ride)),
                  );
                  _loadAll();
                },
              ),
            const SizedBox(height: 24),
          ],
          _sectionHeader('Recent History'),
          if (_history.isEmpty)
            const Padding(
              padding: EdgeInsets.symmetric(vertical: 32),
              child: Center(
                child: Text('No past rides yet', style: TextStyle(color: AppColors.onSurfaceVariant)),
              ),
            )
          else ...[
            for (final ride in _history)
              _RideCard(
                ride: ride,
                onTap: () {
                  Navigator.of(context).push(
                    MaterialPageRoute(builder: (_) => TripDetailsScreen(rideId: ride.id)),
                  );
                },
              ),
            _buildFooter(),
          ],
        ],
      ),
    );
  }

  Widget _sectionHeader(String title) {
    return Padding(
      padding: const EdgeInsets.only(left: 4, bottom: 12),
      child: Text(
        title,
        style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold, color: AppColors.onSurface),
      ),
    );
  }

  Widget _buildFooter() {
    if (_isLastPage) return const SizedBox(height: 24);
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 16),
      child: Center(
        child: _isLoadingMore
            ? const CircularProgressIndicator(color: AppColors.primary)
            : OutlinedButton(
                onPressed: _loadMore,
                child: const Text('Load More History'),
              ),
      ),
    );
  }
}

class _RideCard extends StatelessWidget {
  final Ride ride;
  final bool isActive;
  final VoidCallback onTap;

  const _RideCard({required this.ride, this.isActive = false, required this.onTap});

  @override
  Widget build(BuildContext context) {
    final statusColor = _getStatusColor(ride.status);

    return Container(
      margin: const EdgeInsets.only(bottom: 12),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(
          color: isActive ? AppColors.primary.withValues(alpha: 0.5) : AppColors.outlineVariant.withValues(alpha: 0.3),
          width: isActive ? 2 : 1,
        ),
        boxShadow: [
          BoxShadow(color: Colors.black.withValues(alpha: 0.04), blurRadius: 10, offset: const Offset(0, 4)),
        ],
      ),
      child: Material(
        color: Colors.transparent,
        child: InkWell(
          borderRadius: BorderRadius.circular(16),
          onTap: onTap,
          child: Padding(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Text(
                      _formatDate(ride.createdAt),
                      style: TextStyle(fontSize: 12, color: AppColors.onSurfaceVariant),
                    ),
                    Container(
                      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                      decoration: BoxDecoration(
                        color: statusColor.withValues(alpha: 0.1),
                        borderRadius: BorderRadius.circular(12),
                      ),
                      child: Text(
                        ride.status.name,
                        style: TextStyle(color: statusColor, fontSize: 11, fontWeight: FontWeight.bold),
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 12),
                Row(
                  children: [
                    const CircleAvatar(
                      radius: 14,
                      backgroundColor: AppColors.primaryContainer,
                      child: Icon(Icons.person, size: 16, color: AppColors.onPrimaryContainer),
                    ),
                    const SizedBox(width: 10),
                    Text(ride.customerName, style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 15)),
                    const Spacer(),
                    if (ride.fareAmount != null)
                      Text(
                        'K ${ride.fareAmount!.toStringAsFixed(2)}',
                        style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 16, color: AppColors.primary),
                      ),
                  ],
                ),
                const SizedBox(height: 16),
                _locationRow(Icons.circle, AppColors.primary, ride.pickupAddress ?? 'Pickup'),
                const SizedBox(height: 8),
                _locationRow(Icons.location_on, AppColors.error, ride.dropoffAddress ?? 'Dropoff'),
              ],
            ),
          ),
        ),
      ),
    );
  }

  Widget _locationRow(IconData icon, Color color, String address) {
    return Row(
      children: [
        Icon(icon, size: 14, color: color),
        const SizedBox(width: 10),
        Expanded(
          child: Text(
            address,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            style: const TextStyle(fontSize: 13, color: AppColors.onSurfaceVariant),
          ),
        ),
      ],
    );
  }

  Color _getStatusColor(RideStatus status) {
    switch (status) {
      case RideStatus.COMPLETED:
        return AppColors.primary;
      case RideStatus.CANCELLED:
        return AppColors.error;
      case RideStatus.IN_PROGRESS:
        return Colors.blue;
      case RideStatus.ACCEPTED:
        return Colors.orange;
      default:
        return Colors.grey;
    }
  }

  String _formatDate(DateTime dt) {
    const months = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
    return '${months[dt.month - 1]} ${dt.day}, ${dt.year}';
  }
}
