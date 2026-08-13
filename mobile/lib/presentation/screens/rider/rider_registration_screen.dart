import 'package:flutter/material.dart';
import '../../../core/theme/app_theme.dart';
import '../../../data/services/rider_service.dart';
import '../../widgets/safe_ride_button.dart';
import 'document_upload_screen.dart';

class RiderRegistrationScreen extends StatefulWidget {
  const RiderRegistrationScreen({super.key});

  @override
  State<RiderRegistrationScreen> createState() => _RiderRegistrationScreenState();
}

class _RiderRegistrationScreenState extends State<RiderRegistrationScreen> {
  final _formKey = GlobalKey<FormState>();
  final _licenseController = TextEditingController();
  final _riderService = RiderService();
  bool _isLoading = false;
  bool _checkingExisting = true;

  @override
  void initState() {
    super.initState();
    _checkExistingProfile();
  }

  Future<void> _checkExistingProfile() async {
    try {
      await _riderService.getProfile(); // succeeds only if a profile already exists
      if (!mounted) return;
      // Profile already exists — this screen has nothing left to do.
      Navigator.of(context).pushReplacement(
        MaterialPageRoute(builder: (_) => const DocumentUploadScreen()),
      );
    } on RiderServiceException {
      // No profile yet (expected 404 case) — show the form normally.
      if (!mounted) return;
      setState(() => _checkingExisting = false);
    } catch (_) {
      // Any other error (e.g. network) — let the user try the form, 
      // or the submission will fail with a clearer error.
      if (!mounted) return;
      setState(() => _checkingExisting = false);
    }
  }

  @override
  void dispose() {
    _licenseController.dispose();
    super.dispose();
  }

  String? _validateLicense(String? value) {
    if (value == null || value.trim().isEmpty) return 'License number is required';
    if (value.trim().length > 100) return 'License number must not exceed 100 characters';
    return null;
  }

  Future<void> _handleSubmit() async {
    if (!_formKey.currentState!.validate()) return;
    setState(() => _isLoading = true);

    try {
      await _riderService.registerProfile(
        licenseNumber: _licenseController.text.trim(),
      );
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Rider profile created. Please upload your documents.'),
          backgroundColor: Colors.green,
        ),
      );
      Navigator.of(context).pushReplacement(
        MaterialPageRoute(builder: (_) => const DocumentUploadScreen()),
      );
    } on RiderServiceException catch (e) {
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
    if (_checkingExisting) {
      return const Scaffold(
        backgroundColor: AppColors.surfaceContainerLow,
        body: Center(child: CircularProgressIndicator()),
      );
    }

    return Scaffold(
      backgroundColor: AppColors.surfaceContainerLow,
      body: Column(
        children: [
          // TopAppBar — matches mockup: back arrow, title, help icon
          Container(
            height: 56,
            padding: const EdgeInsets.symmetric(horizontal: 16),
            decoration: BoxDecoration(
              color: Colors.white,
              boxShadow: [
                BoxShadow(color: AppColors.primary.withValues(alpha: 0.06), blurRadius: 20, offset: const Offset(0, 4)),
              ],
            ),
            child: SafeArea(
              bottom: false,
              child: Row(
                children: [
                  IconButton(
                    icon: const Icon(Icons.arrow_back, color: AppColors.primary),
                    onPressed: () => Navigator.of(context).pop(),
                  ),
                  const SizedBox(width: 8),
                  const Text(
                    'Become a Rider',
                    style: TextStyle(fontSize: 20, fontWeight: FontWeight.bold, color: AppColors.primary),
                  ),
                  const Spacer(),
                  Container(
                    width: 36,
                    height: 36,
                    decoration: BoxDecoration(color: AppColors.surfaceContainerLow, shape: BoxShape.circle),
                    child: const Icon(Icons.help_outline, color: AppColors.primary, size: 20),
                  ),
                ],
              ),
            ),
          ),
          Expanded(
            child: SingleChildScrollView(
              padding: const EdgeInsets.fromLTRB(20, 32, 20, 20),
              child: Form(
                key: _formKey,
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    // Visual anchor — matches mockup's circular branded icon
                    Center(
                      child: Column(
                        children: [
                          Container(
                            padding: const EdgeInsets.all(16),
                            decoration: const BoxDecoration(
                              color: AppColors.primaryContainer,
                              shape: BoxShape.circle,
                            ),
                            child: const Icon(Icons.motorcycle, color: AppColors.onPrimaryContainer, size: 40),
                          ),
                          const SizedBox(height: 16),
                          const Text(
                            'Join to earn',
                            style: TextStyle(fontSize: 24, fontWeight: FontWeight.bold, color: AppColors.primary),
                          ),
                          const SizedBox(height: 8),
                          Text(
                            'Add your license number to start the verification process.',
                            textAlign: TextAlign.center,
                            style: TextStyle(fontSize: 14, color: AppColors.onSurfaceVariant),
                          ),
                        ],
                      ),
                    ),
                    const SizedBox(height: 32),

                    // License field, mockup-style: uppercase label, icon-prefixed input, helper text
                    const Padding(
                      padding: EdgeInsets.only(left: 4, bottom: 6),
                      child: Text(
                        'DRIVER\'S LICENSE NUMBER',
                        style: TextStyle(fontSize: 11, fontWeight: FontWeight.w600, color: AppColors.onSurfaceVariant, letterSpacing: 0.8),
                      ),
                    ),
                    TextFormField(
                      controller: _licenseController,
                      validator: _validateLicense,
                      textCapitalization: TextCapitalization.characters,
                      decoration: InputDecoration(
                        hintText: 'Enter your license number',
                        prefixIcon: const Icon(Icons.badge_outlined),
                        filled: true,
                        fillColor: AppColors.surfaceContainerLow,
                        contentPadding: const EdgeInsets.symmetric(vertical: 16, horizontal: 16),
                        border: OutlineInputBorder(borderRadius: BorderRadius.circular(12), borderSide: BorderSide.none),
                        enabledBorder: OutlineInputBorder(borderRadius: BorderRadius.circular(12), borderSide: BorderSide.none),
                        focusedBorder: OutlineInputBorder(
                          borderRadius: BorderRadius.circular(12),
                          borderSide: const BorderSide(color: AppColors.primary, width: 1.5),
                        ),
                      ),
                    ),
                    const Padding(
                      padding: EdgeInsets.only(left: 4, top: 6),
                      child: Text(
                        'Must match the license shown in your uploaded document.',
                        style: TextStyle(fontSize: 11, color: AppColors.outline),
                      ),
                    ),
                    const SizedBox(height: 24),

                    // Trust badge — direct match to mockup's "Safety First Policy" card
                    Container(
                      padding: const EdgeInsets.all(16),
                      decoration: BoxDecoration(
                        color: Colors.white,
                        borderRadius: BorderRadius.circular(12),
                        border: Border.all(color: AppColors.outlineVariant),
                        boxShadow: [
                          BoxShadow(color: AppColors.primary.withValues(alpha: 0.06), blurRadius: 20, offset: const Offset(0, 4)),
                        ],
                      ),
                      child: Row(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Container(
                            padding: const EdgeInsets.all(8),
                            decoration: BoxDecoration(
                              color: AppColors.primary.withValues(alpha: 0.1),
                              borderRadius: BorderRadius.circular(8),
                            ),
                            child: const Icon(Icons.verified_user, color: AppColors.primary, size: 20),
                          ),
                          const SizedBox(width: 12),
                          Expanded(
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                const Text('Verification Process', style: TextStyle(fontSize: 14, fontWeight: FontWeight.w600)),
                                const SizedBox(height: 2),
                                Text(
                                  'Your profile stays Pending until an admin reviews your submitted documents.',
                                  style: TextStyle(fontSize: 12, color: AppColors.onSurfaceVariant),
                                ),
                              ],
                            ),
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ),

          // Sticky footer button — matches mockup's fixed bottom action bar
          Container(
            padding: const EdgeInsets.all(16),
            decoration: BoxDecoration(
              color: Colors.white,
              border: Border(top: BorderSide(color: AppColors.outlineVariant.withValues(alpha: 0.3))),
            ),
            child: SafeArea(
              top: false,
              child: SafeRideButton(
                label: 'Continue',
                isLoading: _isLoading,
                onPressed: _handleSubmit,
              ),
            ),
          ),
        ],
      ),
    );
  }
}