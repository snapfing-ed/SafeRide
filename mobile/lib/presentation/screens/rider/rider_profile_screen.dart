import 'dart:io';
import 'package:flutter/material.dart';
import 'package:image_picker/image_picker.dart';
import '../../../core/theme/app_theme.dart';
import '../../../core/utils/image_compressor.dart';
import '../../../data/models/user_profile.dart';
import '../../../data/models/rider_profile.dart';
import '../../../data/models/vehicle.dart';
import '../../../data/services/user_service.dart';
import '../../../data/services/rider_service.dart';
import '../../../data/services/vehicle_service.dart';
import '../../../data/services/auth_service.dart';
import '../../../data/services/background_location_service.dart';
import '../auth/login_screen.dart';
import 'add_vehicle_screen.dart';
import 'edit_profile_screen.dart';
import 'document_upload_screen.dart';
import '../../widgets/secure_network_image.dart';
import '../../../data/models/document.dart';

class RiderProfileScreen extends StatefulWidget {
  const RiderProfileScreen({super.key});

  @override
  State<RiderProfileScreen> createState() => _RiderProfileScreenState();
}

class _RiderProfileScreenState extends State<RiderProfileScreen> {
  final _userService = UserService();
  final _riderService = RiderService();
  final _vehicleService = VehicleService();
  final _picker = ImagePicker();

  UserProfile? _userProfile;
  RiderProfile? _riderProfile;
  List<Vehicle> _vehicles = [];
  bool _isLoading = true;
  String? _loadError;

  // Per-vehicle state while a photo is being picked/uploaded, keyed by vehicle id.
  final Map<String, bool> _vehiclePhotoUploading = {};

  DocumentUploadResponse? _profilePhoto;
  bool _uploadingProfilePhoto = false;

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
      final userProfile = await _userService.getProfile();

      RiderProfile? riderProfile;
      List<Vehicle> vehicles = [];
      try {
        riderProfile = await _riderService.getProfile();
        vehicles = await _vehicleService.getVehicles();
        final docs = await _riderService.getDocuments();
        _profilePhoto = docs.where((d) => d.documentType == 'PROFILE_PHOTO').firstOrNull;
      } on RiderServiceException {
        // No rider profile yet.
      } on VehicleServiceException {
        // Rider profile exists but vehicle fetch failed.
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

  // â”€â”€â”€ Profile photo upload â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

  Future<void> _pickAndUploadProfilePhoto() async {
    final source = await showModalBottomSheet<ImageSource>(
      context: context,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(20)),
      ),
      builder: (context) => SafeArea(
        child: Wrap(
          children: [
            ListTile(
              leading: const Icon(Icons.camera_alt_outlined, color: AppColors.primary),
              title: const Text('Take a photo'),
              onTap: () => Navigator.of(context).pop(ImageSource.camera),
            ),
            ListTile(
              leading: const Icon(Icons.photo_library_outlined, color: AppColors.primary),
              title: const Text('Choose from gallery'),
              onTap: () => Navigator.of(context).pop(ImageSource.gallery),
            ),
          ],
        ),
      ),
    );
    if (source == null) return;

    final picked = await _picker.pickImage(source: source, imageQuality: 90);
    if (picked == null) return;

    setState(() => _uploadingProfilePhoto = true);
    try {
      final compressed = await ImageCompressor.compress(File(picked.path));
      final result = await _riderService.uploadDocument(
        type: SafeRideDocumentType.profilePhoto,
        file: compressed,
      );
      if (!mounted) return;
      // Shown instantly - profile photos aren't subject to the same
      // pending-review gate as license/ID documents, since the avatar
      // is purely cosmetic and doesn't affect verification status.
      setState(() => _profilePhoto = result);
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Profile photo updated.'), backgroundColor: Colors.green),
      );
    } on RiderServiceException catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(e.message), backgroundColor: AppColors.error),
      );
    } finally {
      if (mounted) setState(() => _uploadingProfilePhoto = false);
    }
  }

  // â”€â”€â”€ Vehicle photo upload â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

  Future<void> _pickAndUploadVehiclePhoto(Vehicle vehicle) async {
    final source = await showModalBottomSheet<ImageSource>(
      context: context,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(20)),
      ),
      builder: (context) => SafeArea(
        child: Wrap(
          children: [
            ListTile(
              leading: const Icon(Icons.camera_alt_outlined, color: AppColors.primary),
              title: const Text('Take a photo'),
              onTap: () => Navigator.of(context).pop(ImageSource.camera),
            ),
            ListTile(
              leading: const Icon(Icons.photo_library_outlined, color: AppColors.primary),
              title: const Text('Choose from gallery'),
              onTap: () => Navigator.of(context).pop(ImageSource.gallery),
            ),
          ],
        ),
      ),
    );
    if (source == null) return;

    final picked = await _picker.pickImage(source: source, imageQuality: 90);
    if (picked == null) return;

    setState(() => _vehiclePhotoUploading[vehicle.id] = true);
    try {
      final compressed = await ImageCompressor.compress(File(picked.path));
      await _vehicleService.uploadPhoto(
        vehicleId: vehicle.id,
        file: compressed,
      );
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Vehicle photo updated.'), backgroundColor: Colors.green),
      );
      await _loadAll(); // Refresh to show new photo
    } on VehicleServiceException catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(e.message), backgroundColor: AppColors.error),
      );
    } finally {
      if (mounted) setState(() => _vehiclePhotoUploading[vehicle.id] = false);
    }
  }

  Future<void> _handleLogout() async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text("Log out?"),
        content: const Text("You will need to log in again to continue."),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(context).pop(false),
            child: const Text("Cancel"),
          ),
          TextButton(
            onPressed: () => Navigator.of(context).pop(true),
            child: const Text("Log Out", style: TextStyle(color: AppColors.error)),
          ),
        ],
      ),
    );
    if (confirmed != true) return;

    // Stop posting location under a token that is about to be invalidated --
    // matters if the rider is online when they log out.
    await BackgroundLocationService.stop();
    await AuthService().logout();

    if (!mounted) return;
    Navigator.of(context).pushAndRemoveUntil(
      MaterialPageRoute(builder: (_) => const LoginScreen()),
      (route) => false,
    );
  }

  Future<void> _confirmDeleteVehicle(Vehicle vehicle) async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Remove this vehicle?'),
        content: Text(
          '${vehicle.make} ${vehicle.model} (${vehicle.plateNumber}) will be permanently removed from your account. This cannot be undone.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(context).pop(false),
            child: const Text('Cancel'),
          ),
          TextButton(
            onPressed: () => Navigator.of(context).pop(true),
            child: const Text('Remove', style: TextStyle(color: AppColors.error)),
          ),
        ],
      ),
    );

    if (confirmed != true) return;

    try {
      await _vehicleService.deleteVehicle(vehicle.id);
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Vehicle removed.')),
      );
      await _loadAll();
    } on VehicleServiceException catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(e.message), backgroundColor: AppColors.error),
      );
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
              _buildDocumentsSection(),
              const SizedBox(height: 32),
              _buildSignOutButton(),
              const SizedBox(height: 24),
            ],
          ],
        ),
      ),
    );
  }

  Widget _buildHero(UserProfile user) {
    return Column(
      children: [
        Stack(
          children: [
            GestureDetector(
              onTap: _riderProfile != null ? _pickAndUploadProfilePhoto : null,
              child: ClipRRect(
                borderRadius: BorderRadius.circular(48),
                child: Container(
                  width: 96,
                  height: 96,
                  decoration: const BoxDecoration(color: AppColors.primaryContainer, shape: BoxShape.circle),
                  child: _uploadingProfilePhoto
                      ? const Center(child: CircularProgressIndicator(color: Colors.white))
                      : (_profilePhoto?.filePath != null
                      ? SecureNetworkImage(relativePath: _profilePhoto!.filePath!, width: 96, height: 96)
                      : Icon(Icons.person, color: AppColors.onPrimaryContainer, size: 48)),
                ),
              ),
            ),
            if (_riderProfile != null && !_uploadingProfilePhoto)
              Positioned(
                right: 0,
                bottom: 0,
                child: Container(
                  padding: const EdgeInsets.all(6),
                  decoration: const BoxDecoration(
                    color: AppColors.primary,
                    shape: BoxShape.circle,
                    border: Border.fromBorderSide(BorderSide(color: Colors.white, width: 2)),
                  ),
                  child: const Icon(Icons.camera_alt, color: Colors.white, size: 14),
                ),
              ),
          ],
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
      'APPROVED' => (Colors.green.withValues(alpha: 0.1), Colors.green, Icons.check_circle),
      'REJECTED' => (AppColors.error.withValues(alpha: 0.1), AppColors.error, Icons.cancel),
      'SUSPENDED' => (Colors.grey.withValues(alpha: 0.1), Colors.grey, Icons.block),
      _ => (Colors.orange.withValues(alpha: 0.1), Colors.orange, Icons.error),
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
              border: Border.all(color: AppColors.outlineVariant.withValues(alpha: 0.3)),
            ),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    ClipRRect(
                      borderRadius: BorderRadius.circular(10),
                      child: v.photoUrl != null
                          ? SecureNetworkImage(
                        relativePath: v.photoUrl!,
                        width: 56,
                        height: 56,
                      )
                          : Container(
                        width: 56,
                        height: 56,
                        color: AppColors.surfaceContainerLow,
                        child: const Icon(Icons.motorcycle, color: AppColors.primary),
                      ),
                    ),
                    const SizedBox(width: 16),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text('${v.make} ${v.model}', style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w600)),
                          Text('${v.color} - ${v.plateNumber}',
                              style: TextStyle(fontSize: 13, color: AppColors.onSurfaceVariant)),
                        ],
                      ),
                    ),
                    PopupMenuButton<String>(
                      icon: const Icon(Icons.more_vert, color: AppColors.onSurfaceVariant),
                      onSelected: (value) {
                        if (value == 'photo') _pickAndUploadVehiclePhoto(v);
                        if (value == 'delete') _confirmDeleteVehicle(v);
                      },
                      itemBuilder: (context) => [
                        PopupMenuItem(
                          value: 'photo',
                          child: Row(
                            children: [
                              const Icon(Icons.add_a_photo_outlined, size: 18, color: AppColors.primary),
                              const SizedBox(width: 8),
                              Text(v.photoUrl != null ? 'Change Photo' : 'Add Photo'),
                            ],
                          ),
                        ),
                        const PopupMenuItem(
                          value: 'delete',
                          child: Row(
                            children: [
                              Icon(Icons.delete_outline, size: 18, color: AppColors.error),
                              SizedBox(width: 8),
                              Text('Remove Vehicle', style: TextStyle(color: AppColors.error)),
                            ],
                          ),
                        ),
                      ],
                    ),
                  ],
                ),
                if (_vehiclePhotoUploading[v.id] == true)
                  const Padding(
                    padding: EdgeInsets.only(top: 12),
                    child: LinearProgressIndicator(),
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

  Widget _buildDocumentsSection() {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        const Text('Documents & Verification', style: TextStyle(fontSize: 18, fontWeight: FontWeight.w600)),
        const SizedBox(height: 12),
        Material(
          color: Colors.white,
          borderRadius: BorderRadius.circular(12),
          child: InkWell(
            borderRadius: BorderRadius.circular(12),
            onTap: () async {
              await Navigator.of(context).push(
                MaterialPageRoute(builder: (_) => const DocumentUploadScreen()),
              );
              _loadAll();
            },
            child: Container(
              padding: const EdgeInsets.all(16),
              decoration: BoxDecoration(
                borderRadius: BorderRadius.circular(12),
                border: Border.all(color: AppColors.outlineVariant.withValues(alpha: 0.3)),
              ),
              child: Row(
                children: [
                  Container(
                    padding: const EdgeInsets.all(8),
                    decoration: BoxDecoration(
                      color: AppColors.primary.withValues(alpha: 0.1),
                      borderRadius: BorderRadius.circular(8),
                    ),
                    child: const Icon(Icons.folder_outlined, color: AppColors.primary),
                  ),
                  const SizedBox(width: 12),
                  const Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text('My Documents', style: TextStyle(fontSize: 15, fontWeight: FontWeight.w600)),
                        SizedBox(height: 2),
                        Text(
                          'License, ID, permit, and profile photo',
                          style: TextStyle(fontSize: 12, color: AppColors.onSurfaceVariant),
                        ),
                      ],
                    ),
                  ),
                  const Icon(Icons.chevron_right, color: AppColors.outline),
                ],
              ),
            ),
          ),
        ),
      ],
    );
  }

  Widget _buildSignOutButton() {
    return SizedBox(
      width: double.infinity,
      height: 48,
      child: OutlinedButton.icon(
        onPressed: _handleLogout,
        icon: const Icon(Icons.logout, color: AppColors.error),
        label: const Text('Sign Out', style: TextStyle(color: AppColors.error, fontWeight: FontWeight.w600)),
        style: OutlinedButton.styleFrom(
          side: const BorderSide(color: AppColors.error, width: 1.5),
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(24)),
        ),
      ),
    );
  }
}
