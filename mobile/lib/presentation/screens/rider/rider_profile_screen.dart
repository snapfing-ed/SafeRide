import 'package:flutter/material.dart';
import '../../../core/theme/app_theme.dart';
import '../../../data/models/user_profile.dart';
import '../../../data/models/rider_profile.dart';
import '../../../data/models/vehicle.dart';
import '../../../data/services/user_service.dart';
import '../../../data/services/rider_service.dart';
import '../../../data/services/vehicle_service.dart';
import 'add_vehicle_screen.dart';
import 'edit_profile_screen.dart';

class RiderProfileScreen extends StatefulWidget {
  const RiderProfileScreen({super.key});

  @override
  State<RiderProfileScreen> createState() => _RiderProfileScreenState();
}

class _RiderProfileScreenState extends State<RiderProfileScreen> {
  final _userService = UserService();
  final _riderService = RiderService();
  final _vehicleService = VehicleService();

  UserProfile? _userProfile;
  RiderProfile? _riderProfile; // null if this account isn't a verified/registered rider
  List<Vehicle> _vehicles = [];
  bool _isLoading = true;
  String? _loadError;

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
      // UserProfile is mandatory — every account has one. Fetch it first
      // so a failure here surfaces as a real error, not a blank screen.
      final userProfile = await _userService.getProfile();

      // RiderProfile is optional — a CUSTOMER account or a RIDER who
      // hasn't registered yet legitimately has none. Don't let its
      // absence block the rest of the screen from rendering.
      RiderProfile? riderProfile;
      List<Vehicle> vehicles = [];
      try {
        riderProfile = await _riderService.getProfile();
        vehicles = await _vehicleService.getVehicles();
      } on RiderServiceException {
        // No rider profile yet — fine, just show personal info.
      } on VehicleServiceException {
        // Rider profile exists but vehicle fetch failed — don't block
        // the rest of the screen over this alone.
      }

      if (!mounted) return;
      setState(() {
        _userProfile = userProfile;
        _riderProfile = riderProfile;
        _vehicles = vehicles;
        _isLoading = false;
      });
    } on UserServiceException catch (e) {
      if (!mounted) return;
      setState(() {
        _loadError = e.message;
        _isLoading = false;
      });
    } catch (_) {
      if (!mounted) return;
      setState(() {
        _loadError = 'Something went wrong loading your profile.';
        _isLoading = false;
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    if (_isLoading) {
      return const Scaffold(body: Center(child: CircularProgressIndicator()));
    }
    if (_loadError != null) {
      return Scaffold(
        body: Center(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Text(_loadError!, textAlign: TextAlign.center),
              const SizedBox(height: 12),
              TextButton(onPressed: _loadAll, child: const Text('Retry')),
            ],
          ),
        ),
      );
    }

    final user = _userProfile!;

    return Scaffold(
      backgroundColor: AppColors.surfaceContainerLow,
      body: RefreshIndicator(
        onRefresh: _loadAll,
        child: ListView(
          padding: const EdgeInsets.fromLTRB(16, 24, 16, 24),
          children: [
            _buildHero(user),
            const SizedBox(height: 32),
            _buildPersonalInfo(user),
            const SizedBox(height: 32),
            if (_riderProfile != null) ...[
              _buildVehicleSection(),
              const SizedBox(height: 32),
            ],
          ],
        ),
      ),
    );
  }

  Widget _buildHero(UserProfile user) {
    return Column(
      children: [
        Container(
          width: 96,
          height: 96,
          decoration: const BoxDecoration(color: AppColors.primaryContainer, shape: BoxShape.circle),
          child: Icon(Icons.person, color: AppColors.onPrimaryContainer, size: 48),
        ),
        const SizedBox(height: 16),
        Text(
          '${user.firstName} ${user.lastName}',
          style: const TextStyle(fontSize: 24, fontWeight: FontWeight.bold),
        ),
        if (_riderProfile != null) ...[
          const SizedBox(height: 8),
          _buildStatusBadge(_riderProfile!.verificationStatus),
        ],
      ],
    );
  }

  Widget _buildStatusBadge(String status) {
    final (bg, fg, icon) = switch (status) {
      'APPROVED' => (Colors.green.withOpacity(0.1), Colors.green, Icons.check_circle),
      'REJECTED' => (AppColors.error.withOpacity(0.1), AppColors.error, Icons.cancel),
      'SUSPENDED' => (Colors.grey.withOpacity(0.1), Colors.grey, Icons.block),
      _ => (Colors.orange.withOpacity(0.1), Colors.orange, Icons.error), // PENDING
    };
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
      decoration: BoxDecoration(color: bg, borderRadius: BorderRadius.circular(20)),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(icon, size: 16, color: fg),
          const SizedBox(width: 6),
          Text(status[0] + status.substring(1).toLowerCase(),
              style: TextStyle(color: fg, fontWeight: FontWeight.w600, fontSize: 13)),
        ],
      ),
    );
  }

  Widget _buildPersonalInfo(UserProfile user) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            const Text('Personal Information', style: TextStyle(fontSize: 18, fontWeight: FontWeight.w600)),
            TextButton(
              onPressed: () async {
                final updated = await Navigator.of(context).push<bool>(
                  MaterialPageRoute(builder: (_) => EditProfileScreen(user: user)),
                );
                if (updated == true) _loadAll();
              },
              child: const Text('Edit'),
            ),
          ],
        ),
        const SizedBox(height: 12),
        _infoCard('Full Name', '${user.firstName} ${user.lastName}'),
        const SizedBox(height: 8),
        _infoCard('Phone Number', user.phoneNumber ?? 'Not provided'),
        const SizedBox(height: 8),
        _infoCard('Email Address', user.email),
      ],
    );
  }

  Widget _infoCard(String label, String value) {
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(color: Colors.white, borderRadius: BorderRadius.circular(12)),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(label, style: TextStyle(fontSize: 12, color: AppColors.onSurfaceVariant)),
          const SizedBox(height: 2),
          Text(value, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w600)),
        ],
      ),
    );
  }

  Widget _buildVehicleSection() {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        const Text('Vehicle Details', style: TextStyle(fontSize: 18, fontWeight: FontWeight.w600)),
        const SizedBox(height: 12),
        for (final v in _vehicles) ...[
          Container(
            padding: const EdgeInsets.all(16),
            margin: const EdgeInsets.only(bottom: 12),
            decoration: BoxDecoration(
              color: Colors.white,
              borderRadius: BorderRadius.circular(12),
              border: Border.all(color: AppColors.outlineVariant.withOpacity(0.3)),
            ),
            child: Row(
              children: [
                Container(
                  width: 56,
                  height: 56,
                  decoration: BoxDecoration(
                    color: AppColors.surfaceContainerLow,
                    borderRadius: BorderRadius.circular(10),
                  ),
                  child: const Icon(Icons.motorcycle, color: AppColors.primary),
                ),
                const SizedBox(width: 16),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text('${v.make} ${v.model}', style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w600)),
                      Text('${v.color} • ${v.plateNumber}',
                          style: TextStyle(fontSize: 13, color: AppColors.onSurfaceVariant)),
                    ],
                  ),
                ),
              ],
            ),
          ),
        ],
        OutlinedButton.icon(
          onPressed: () async {
            final added = await Navigator.of(context).push<bool>(
              MaterialPageRoute(builder: (_) => const AddVehicleScreen()),
            );
            if (added == true) _loadAll();
          },
          icon: const Icon(Icons.add),
          label: const Text('Add New Vehicle'),
          style: OutlinedButton.styleFrom(
            minimumSize: const Size(double.infinity, 56),
            side: BorderSide(color: AppColors.outlineVariant, style: BorderStyle.solid, width: 2),
          ),
        ),
      ],
    );
  }
}