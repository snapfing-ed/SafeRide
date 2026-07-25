import 'dart:io';
import 'package:flutter/material.dart';
import 'package:image_picker/image_picker.dart';
import '../../../core/theme/app_theme.dart';
import '../../../core/utils/image_compressor.dart';
import '../../../data/services/vehicle_service.dart';
import '../../widgets/safe_ride_button.dart';

class AddVehicleScreen extends StatefulWidget {
  const AddVehicleScreen({super.key});

  @override
  State<AddVehicleScreen> createState() => _AddVehicleScreenState();
}

class _AddVehicleScreenState extends State<AddVehicleScreen> {
  final _formKey = GlobalKey<FormState>();
  final _makeController = TextEditingController();
  final _modelController = TextEditingController();
  final _yearController = TextEditingController();
  final _colorController = TextEditingController();
  final _plateController = TextEditingController();
  final _vehicleService = VehicleService();
  final _picker = ImagePicker();

  File? _pendingPhoto;
  bool _isLoading = false;

  @override
  void dispose() {
    _makeController.dispose();
    _modelController.dispose();
    _yearController.dispose();
    _colorController.dispose();
    _plateController.dispose();
    super.dispose();
  }

  String? _required(String? v, String label) =>
      (v == null || v.trim().isEmpty) ? '$label is required' : null;

  String? _validateYear(String? v) {
    if (v == null || v.trim().isEmpty) return 'Year is required';
    final year = int.tryParse(v.trim());
    if (year == null || year < 1980 || year > 2100) return 'Enter a valid year';
    return null;
  }

  Future<void> _pickPhoto() async {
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

    final compressed = await ImageCompressor.compress(File(picked.path));
    if (!mounted) return;
    setState(() => _pendingPhoto = compressed);
  }

  Future<void> _handleSave() async {
    if (!_formKey.currentState!.validate()) return;
    setState(() => _isLoading = true);
    try {
      final vehicle = await _vehicleService.addVehicle(
        plateNumber: _plateController.text.trim(),
        make: _makeController.text.trim(),
        model: _modelController.text.trim(),
        year: int.parse(_yearController.text.trim()),
        color: _colorController.text.trim(),
      );

      // Photo upload is best-effort after creation - the vehicle itself
      // is already saved at this point, so a photo failure shouldn't
      // block the rider from proceeding, just surface a heads-up.
      if (_pendingPhoto != null) {
        try {
          await _vehicleService.uploadPhoto(vehicleId: vehicle.id, file: _pendingPhoto!);
        } on VehicleServiceException catch (_) {
          if (mounted) {
            ScaffoldMessenger.of(context).showSnackBar(
              const SnackBar(
                content: Text('Vehicle saved, but the photo failed to upload. You can add it later.'),
                backgroundColor: Colors.orange,
              ),
            );
          }
        }
      }

      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Vehicle added.'), backgroundColor: Colors.green),
      );
      Navigator.of(context).pop(true);
    } on VehicleServiceException catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(e.message), backgroundColor: AppColors.error),
      );
    } finally {
      if (mounted) setState(() => _isLoading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: AppColors.surfaceContainerLow,
      appBar: AppBar(
        title: const Text('Add Vehicle'),
        backgroundColor: Colors.white,
        foregroundColor: AppColors.primary,
        elevation: 0,
      ),
      body: SingleChildScrollView(
        padding: const EdgeInsets.all(16),
        child: Form(
          key: _formKey,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Center(
                child: Column(
                  children: [
                    Container(
                      width: 80,
                      height: 80,
                      decoration: const BoxDecoration(
                        color: AppColors.primaryContainer,
                        shape: BoxShape.circle,
                      ),
                      child: const Icon(Icons.motorcycle, color: AppColors.onPrimaryContainer, size: 40),
                    ),
                    const SizedBox(height: 16),
                    Text(
                      'Register your motorbike to start accepting rides.',
                      textAlign: TextAlign.center,
                      style: TextStyle(fontSize: 14, color: AppColors.onSurfaceVariant),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 32),

              _sectionHeader('Vehicle Details'),
              const SizedBox(height: 12),
              Row(
                children: [
                  Expanded(
                    child: TextFormField(
                      controller: _makeController,
                      validator: (v) => _required(v, 'Make'),
                      decoration: _fieldDecoration('Make', hint: 'Bajaj'),
                    ),
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: TextFormField(
                      controller: _modelController,
                      validator: (v) => _required(v, 'Model'),
                      decoration: _fieldDecoration('Model', hint: 'Boxer'),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 16),
              Row(
                children: [
                  Expanded(
                    child: TextFormField(
                      controller: _yearController,
                      keyboardType: TextInputType.number,
                      validator: _validateYear,
                      decoration: _fieldDecoration('Year', hint: '2023'),
                    ),
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: TextFormField(
                      controller: _colorController,
                      validator: (v) => _required(v, 'Color'),
                      decoration: _fieldDecoration('Color', hint: 'Red'),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 16),
              TextFormField(
                controller: _plateController,
                textCapitalization: TextCapitalization.characters,
                validator: (v) => _required(v, 'Registration number'),
                decoration: _fieldDecoration('Registration Number', hint: 'ABC 1234'),
              ),
              const SizedBox(height: 32),

              _sectionHeader('Documentation'),
              const SizedBox(height: 12),
              _photoUploadCard(),
              const SizedBox(height: 12),
              _disabledUploadCard(
                icon: Icons.description_outlined,
                title: 'Insurance Document',
                subtitle: 'Coming soon',
              ),
              const SizedBox(height: 32),

              SafeRideButton(
                label: 'Save Vehicle',
                isLoading: _isLoading,
                onPressed: _handleSave,
              ),
            ],
          ),
        ),
      ),
    );
  }

  Widget _sectionHeader(String title) {
    return Row(
      children: [
        Container(width: 6, height: 24, decoration: BoxDecoration(
            color: AppColors.primary, borderRadius: BorderRadius.circular(3))),
        const SizedBox(width: 8),
        Text(title, style: const TextStyle(fontSize: 18, fontWeight: FontWeight.w600)),
      ],
    );
  }

  InputDecoration _fieldDecoration(String label, {required String hint}) {
    return InputDecoration(
      labelText: label,
      hintText: hint,
      filled: true,
      fillColor: AppColors.surfaceContainerLow,
      contentPadding: const EdgeInsets.symmetric(vertical: 16, horizontal: 16),
      border: OutlineInputBorder(borderRadius: BorderRadius.circular(12), borderSide: BorderSide.none),
      enabledBorder: OutlineInputBorder(borderRadius: BorderRadius.circular(12), borderSide: BorderSide.none),
      focusedBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(12),
        borderSide: const BorderSide(color: AppColors.primary, width: 1.5),
      ),
    );
  }

  Widget _photoUploadCard() {
    return InkWell(
      borderRadius: BorderRadius.circular(12),
      onTap: _pickPhoto,
      child: Container(
        padding: const EdgeInsets.all(16),
        decoration: BoxDecoration(
          color: Colors.white,
          borderRadius: BorderRadius.circular(12),
          border: Border.all(color: AppColors.outlineVariant, width: 2),
        ),
        child: _pendingPhoto != null
            ? Row(
          children: [
            ClipRRect(
              borderRadius: BorderRadius.circular(8),
              child: Image.file(_pendingPhoto!, width: 56, height: 56, fit: BoxFit.cover),
            ),
            const SizedBox(width: 12),
            const Expanded(
              child: Text('Photo selected - tap to change', style: TextStyle(fontWeight: FontWeight.w600)),
            ),
          ],
        )
            : Column(
          children: [
            const Icon(Icons.add_a_photo_outlined, color: AppColors.primary, size: 28),
            const SizedBox(height: 8),
            const Text('Vehicle Photo', style: TextStyle(fontWeight: FontWeight.w600)),
            Text('Tap to add (optional)', style: TextStyle(fontSize: 12, color: AppColors.onSurfaceVariant)),
          ],
        ),
      ),
    );
  }

  Widget _disabledUploadCard({required IconData icon, required String title, required String subtitle}) {
    return Opacity(
      opacity: 0.5,
      child: Container(
        padding: const EdgeInsets.all(20),
        decoration: BoxDecoration(
          color: Colors.white,
          borderRadius: BorderRadius.circular(12),
          border: Border.all(color: AppColors.outlineVariant, width: 2, style: BorderStyle.solid),
        ),
        child: Column(
          children: [
            Icon(icon, color: AppColors.primary, size: 28),
            const SizedBox(height: 8),
            Text(title, style: const TextStyle(fontWeight: FontWeight.w600)),
            Text(subtitle, style: TextStyle(fontSize: 12, color: AppColors.onSurfaceVariant)),
          ],
        ),
      ),
    );
  }
}