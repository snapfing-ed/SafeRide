import 'package:flutter/material.dart';
import '../../../core/theme/app_theme.dart';
import '../../../data/services/rider_service.dart';
import '../../../data/models/rider_profile.dart';
import '../rider/rider_registration_screen.dart';
import '../rider/document_upload_screen.dart';
import '../rider/rider_profile_screen.dart';
import '../home/rider_dashboard.dart';

class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key});

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  int _currentTab = 0;

  static const _tabs = [
    _HomeTab(),
    _RidesTabPlaceholder(),
    RiderProfileScreen(),
  ];

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: AppColors.surfaceContainerLow,
      body: SafeArea(
        child: IndexedStack(
          index: _currentTab,
          children: _tabs,
        ),
      ),
      bottomNavigationBar: NavigationBar(
        selectedIndex: _currentTab,
        onDestinationSelected: (i) => setState(() => _currentTab = i),
        destinations: const [
          NavigationDestination(icon: Icon(Icons.home_outlined), selectedIcon: Icon(Icons.home), label: 'Home'),
          NavigationDestination(icon: Icon(Icons.motorcycle_outlined), selectedIcon: Icon(Icons.motorcycle), label: 'Rides'),
          NavigationDestination(icon: Icon(Icons.person_outline), selectedIcon: Icon(Icons.person), label: 'Profile'),
        ],
      ),
    );
  }
}

class _RidesTabPlaceholder extends StatelessWidget {
  const _RidesTabPlaceholder();

  @override
  Widget build(BuildContext context) {
    return const Center(child: Text('Ride features built in a later step'));
  }
}

// ─────────────────────────────────────────────────────────────
// Everything below is your existing Home tab content, unchanged
// other than being wrapped in its own widget.
// ─────────────────────────────────────────────────────────────

class _HomeTab extends StatefulWidget {
  const _HomeTab();

  @override
  State<_HomeTab> createState() => _HomeTabState();
}

class _HomeTabState extends State<_HomeTab> {
  final _riderService = RiderService();

  RiderProfile? _riderProfile;
  bool _needsRiderRegistration = false;
  bool _checkingRiderStatus = true;
  bool _hasUploadedAnyDocument = false;

  @override
  void initState() {
    super.initState();
    _checkRiderStatus();
  }

  Future<void> _checkRiderStatus() async {
    try {
      final profile = await _riderService.getProfile();
      bool hasDocuments = false;

      if (profile.verificationStatus == 'PENDING') {
        try {
          final docs = await _riderService.getDocuments();
          hasDocuments = docs.isNotEmpty;
        } catch (_) {
          // Default to false if check fails
        }
      }

      if (!mounted) return;
      setState(() {
        _riderProfile = profile;
        _hasUploadedAnyDocument = hasDocuments;
        _checkingRiderStatus = false;
      });
    } on RiderServiceException catch (e) {
      if (!mounted) return;
      final isNotFound = e.statusCode == 404;
      setState(() {
        _needsRiderRegistration = isNotFound;
        _checkingRiderStatus = false;
      });
    } catch (_) {
      if (!mounted) return;
      setState(() => _checkingRiderStatus = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final showDashboard = !_checkingRiderStatus &&
        _riderProfile != null &&
        _riderProfile!.verificationStatus == 'APPROVED';

    return Column(
      children: [
        if (!_checkingRiderStatus) _buildRiderStatusBanner(),
        Expanded(
          child: _checkingRiderStatus
              ? const Center(child: CircularProgressIndicator())
              : showDashboard
              ? RiderDashboard(
            profile: _riderProfile!,
            onProfileUpdated: (updated) {
              setState(() => _riderProfile = updated);
            },
          )
              : const Center(child: Text('Complete verification to see your dashboard.')),
        ),
      ],
    );
  }

  Widget _buildRiderStatusBanner() {
    if (_needsRiderRegistration) {
      return _Banner(
        icon: Icons.badge_outlined,
        message: 'Complete your rider verification to start accepting rides.',
        actionLabel: 'Get Verified',
        color: AppColors.primary,
        onTap: () => Navigator.of(context).push(
          MaterialPageRoute(builder: (_) => const RiderRegistrationScreen()),
        ),
      );
    }

    if (_riderProfile != null && _riderProfile!.verificationStatus == 'PENDING') {
      if (!_hasUploadedAnyDocument) {
        return _Banner(
          icon: Icons.upload_file_outlined,
          message: 'License submitted. Now upload your documents to complete verification.',
          actionLabel: 'Upload Documents',
          color: AppColors.primary,
          onTap: () => Navigator.of(context).push(
            MaterialPageRoute(builder: (_) => const DocumentUploadScreen()),
          ),
        );
      }
      return const _Banner(
        icon: Icons.hourglass_top,
        message: 'Your documents are under review. We\'ll notify you once approved.',
        color: Colors.orange,
      );
    }

    if (_riderProfile != null && _riderProfile!.verificationStatus == 'REJECTED') {
      return _Banner(
        icon: Icons.error_outline,
        message: _riderProfile!.rejectionReason != null
            ? 'Verification rejected: ${_riderProfile!.rejectionReason}'
            : 'Your verification was rejected. Please review and resubmit.',
        actionLabel: 'Upload Documents',
        color: AppColors.error,
        onTap: () => Navigator.of(context).push(
          MaterialPageRoute(builder: (_) => const DocumentUploadScreen()),
        ),
      );
    }

    return const SizedBox.shrink();
  }
}

class _Banner extends StatelessWidget {
  final IconData icon;
  final String message;
  final String? actionLabel;
  final Color color;
  final VoidCallback? onTap;

  const _Banner({
    required this.icon,
    required this.message,
    this.actionLabel,
    required this.color,
    this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    return Container(
      width: double.infinity,
      margin: const EdgeInsets.all(12),
      padding: const EdgeInsets.all(12),
      decoration: BoxDecoration(
        color: color.withOpacity(0.1),
        borderRadius: BorderRadius.circular(12),
        border: Border.all(color: color.withOpacity(0.3)),
      ),
      child: Row(
        children: [
          Icon(icon, color: color, size: 20),
          const SizedBox(width: 8),
          Expanded(
            child: Text(message, style: TextStyle(color: color, fontSize: 13, fontWeight: FontWeight.w500)),
          ),
          if (actionLabel != null && onTap != null)
            TextButton(
              onPressed: onTap,
              child: Text(actionLabel!, style: TextStyle(color: color, fontWeight: FontWeight.bold)),
            ),
        ],
      ),
    );
  }
}