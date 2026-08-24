import 'package:flutter/material.dart';
import '../../../core/theme/app_theme.dart';
import '../../../data/models/ride.dart';
import '../../../data/services/ride_service.dart';
import 'trip_details_screen.dart';

class RideHistoryScreen extends StatefulWidget {
  const RideHistoryScreen({super.key});

  @override
  State<RideHistoryScreen> createState() => _RideHistoryScreenState();
}

class _RideHistoryScreenState extends State<RideHistoryScreen> {
  final _rideService = RideService();

  final List<Ride> _rides = [];
  int _page = 0;
  bool _isLastPage = false;
  bool _isLoading = true;
  bool _isLoadingMore = false;
  String? _loadError;

  static const _pageSize = 10;

  @override
  void initState() {
    super.initState();
    _loadFirstPage();
  }

  Future<void> _loadFirstPage() async {
    setState(() {
      _isLoading = true;
      _loadError = null;
    });
    try {
      final page = await _rideService.getHistory(page: 0, size: _pageSize);
      if (!mounted) return;
      setState(() {
        _rides
          ..clear()
          ..addAll(page.rides);
        _page = 0;
        _isLastPage = page.isLast;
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

  Future<void> _loadMore() async {
    if (_isLoadingMore || _isLastPage) return;
    setState(() => _isLoadingMore = true);
    try {
      final nextPage = _page + 1;
      final page = await _rideService.getHistory(page: nextPage, size: _pageSize);
      if (!mounted) return;
      setState(() {
        _rides.addAll(page.rides);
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

  String _formatDate(DateTime dt) {
    const months = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
    final hour12 = dt.hour % 12 == 0 ? 12 : dt.hour % 12;
    final ampm = dt.hour < 12 ? 'AM' : 'PM';
    final minute = dt.minute.toString().padLeft(2, '0');
    return '${months[dt.month - 1]} ${dt.day}, ${dt.year} · $hour12:$minute $ampm';
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: AppColors.surfaceContainerLow,
      appBar: AppBar(
        title: const Text('Ride History'),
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
            TextButton(onPressed: _loadFirstPage, child: const Text('Retry')),
          ],
        ),
      );
    }
    if (_rides.isEmpty) {
      return Center(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              const Icon(Icons.local_taxi_outlined, size: 48, color: AppColors.onSurfaceVariant),
              const SizedBox(height: 12),
              const Text('No rides yet', style: TextStyle(color: AppColors.onSurfaceVariant)),
            ],
          ),
        ),
      );
    }

    return RefreshIndicator(
      onRefresh: _loadFirstPage,
      child: ListView.builder(
        padding: const EdgeInsets.all(16),
        itemCount: _rides.length + 1,
        itemBuilder: (context, index) {
          if (index == _rides.length) {
            return _buildFooter();
          }
          return _RideHistoryCard(
            ride: _rides[index],
            dateLabel: _formatDate(_rides[index].createdAt),
            onTap: () {
              Navigator.of(context).push(
                MaterialPageRoute(builder: (_) => TripDetailsScreen(rideId: _rides[index].id)),
              );
            },
          );
        },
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

class _RideHistoryCard extends StatelessWidget {
  final Ride ride;
  final String dateLabel;
  final VoidCallback onTap;

  const _RideHistoryCard({required this.ride, required this.dateLabel, required this.onTap});

  (Color, Color, String) get _statusStyle => switch (ride.status) {
        RideStatus.COMPLETED => (AppColors.primaryContainer.withValues(alpha: 0.15), AppColors.primary, 'Completed'),
        RideStatus.CANCELLED => (AppColors.error.withValues(alpha: 0.1), AppColors.error, 'Cancelled'),
        RideStatus.EXPIRED => (AppColors.error.withValues(alpha: 0.1), AppColors.error, 'Expired'),
        RideStatus.IN_PROGRESS => (Colors.blue.withValues(alpha: 0.1), Colors.blue, 'In Progress'),
        RideStatus.ACCEPTED => (Colors.orange.withValues(alpha: 0.1), Colors.orange, 'Accepted'),
        RideStatus.REQUESTED => (Colors.grey.withValues(alpha: 0.1), Colors.grey, 'Requested'),
      };

  @override
  Widget build(BuildContext context) {
    final (bg, fg, label) = _statusStyle;
    final cancelled = ride.status == RideStatus.CANCELLED || ride.status == RideStatus.EXPIRED;

    return Material(
      color: Colors.white,
      borderRadius: BorderRadius.circular(16),
      child: InkWell(
        borderRadius: BorderRadius.circular(16),
        onTap: onTap,
        child: Container(
          margin: const EdgeInsets.only(bottom: 12),
          padding: const EdgeInsets.all(16),
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(16),
            border: Border.all(color: AppColors.outlineVariant.withValues(alpha: 0.3)),
          ),
          child: Opacity(
            opacity: cancelled ? 0.75 : 1.0,
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(dateLabel, style: TextStyle(fontSize: 12, color: AppColors.onSurfaceVariant)),
                        const SizedBox(height: 4),
                        Text(
                          ride.fareAmount != null ? 'K ${ride.fareAmount!.toStringAsFixed(2)}' : '--',
                          style: TextStyle(
                            fontSize: 18,
                            fontWeight: FontWeight.w600,
                            decoration: cancelled ? TextDecoration.lineThrough : null,
                            color: cancelled ? AppColors.onSurfaceVariant : AppColors.onSurface,
                          ),
                        ),
                      ],
                    ),
                    Container(
                      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
                      decoration: BoxDecoration(color: bg, borderRadius: BorderRadius.circular(20)),
                      child: Text(label, style: TextStyle(color: fg, fontWeight: FontWeight.w600, fontSize: 12)),
                    ),
                  ],
                ),
                if (ride.riderName != null) ...[
                  const SizedBox(height: 12),
                  Row(
                    children: [
                      const CircleAvatar(
                        radius: 16,
                        backgroundColor: AppColors.primaryContainer,
                        child: Icon(Icons.person, size: 18, color: AppColors.onPrimaryContainer),
                      ),
                      const SizedBox(width: 10),
                      Text(ride.riderName!, style: const TextStyle(fontWeight: FontWeight.w500)),
                    ],
                  ),
                ],
                const SizedBox(height: 10),
                Row(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Icon(Icons.circle, size: 8, color: AppColors.primary),
                    const SizedBox(width: 10),
                    Expanded(
                      child: Text(
                        ride.pickupAddress ?? 'Pickup location',
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: const TextStyle(fontSize: 13),
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 4),
                Row(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Icon(Icons.location_on, size: 12, color: AppColors.onSurfaceVariant),
                    const SizedBox(width: 9),
                    Expanded(
                      child: Text(
                        ride.dropoffAddress ?? 'Dropoff location',
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: const TextStyle(fontSize: 13),
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}
