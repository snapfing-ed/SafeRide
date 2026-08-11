import "package:flutter/material.dart";
import "../../../core/theme/app_theme.dart";
import "../../../data/models/ride.dart";
import "../../../data/services/ride_service.dart";

/// Week 14 Day 3-4: shown once a ride transitions to COMPLETED. Displays
/// fare/distance/duration (all real, from RideResponse -- no fabricated
/// data per the project's honesty rule) and lets the customer submit a
/// star rating + optional review via POST /rides/{id}/rate.
class RideSummaryScreen extends StatefulWidget {
  final Ride completedRide;
  final RideService? rideService;

  const RideSummaryScreen({
    super.key,
    required this.completedRide,
    this.rideService,
  });

  @override
  State<RideSummaryScreen> createState() => _RideSummaryScreenState();
}

class _RideSummaryScreenState extends State<RideSummaryScreen> {
  late final RideService _rideService;
  final TextEditingController _reviewController = TextEditingController();

  int _selectedStars = 0;
  bool _isSubmitting = false;
  bool _submitted = false;
  String? _errorMessage;

  static const _quickTags = ["Safe Driving", "Very Polite", "Great Bike", "Law-Abiding", "Reckless"];

  @override
  void initState() {
    super.initState();
    _rideService = widget.rideService ?? RideService();
  }

  @override
  void dispose() {
    _reviewController.dispose();
    super.dispose();
  }

  String get _durationText {
    final start = widget.completedRide.startedAt;
    final end = widget.completedRide.completedAt;
    if (start == null || end == null) return "--";
    final mins = end.difference(start).inMinutes;
    return mins < 1 ? "<1 min" : "$mins min${mins == 1 ? '' : 's'}";
  }

  void _toggleTag(String tag) {
    final current = _reviewController.text;
    if (!current.contains(tag)) {
      _reviewController.text = current.isEmpty ? tag : "$current, $tag";
    }
  }

  Future<void> _submitRating() async {
    if (_selectedStars == 0) {
      setState(() => _errorMessage = "Please select a star rating.");
      return;
    }
    setState(() {
      _isSubmitting = true;
      _errorMessage = null;
    });
    try {
      await _rideService.rateRide(
        widget.completedRide.id,
        score: _selectedStars,
        review: _reviewController.text.trim().isEmpty ? null : _reviewController.text.trim(),
      );
      if (!mounted) return;
      setState(() {
        _isSubmitting = false;
        _submitted = true;
      });
    } on RideServiceException catch (e) {
      if (!mounted) return;
      setState(() {
        _isSubmitting = false;
        _errorMessage = e.message;
      });
    }
  }

  void _backToHome() {
    Navigator.of(context).popUntil((route) => route.isFirst);
  }

  @override
  Widget build(BuildContext context) {
    final ride = widget.completedRide;
    return Scaffold(
      backgroundColor: Colors.white,
      body: SafeArea(
        child: SingleChildScrollView(
          padding: const EdgeInsets.all(16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              const SizedBox(height: 16),
              Center(
                child: Column(
                  children: [
                    Container(
                      width: 64,
                      height: 64,
                      decoration: const BoxDecoration(
                        color: AppColors.primaryContainer,
                        shape: BoxShape.circle,
                      ),
                      child: const Icon(Icons.check_circle, color: AppColors.onPrimaryContainer, size: 36),
                    ),
                    const SizedBox(height: 16),
                    const Text(
                      "Ride Completed!",
                      style: TextStyle(fontSize: 24, fontWeight: FontWeight.bold, color: AppColors.onSurface),
                    ),
                    const SizedBox(height: 4),
                    const Text(
                      "Thank you for choosing SafeRide for a safe journey.",
                      textAlign: TextAlign.center,
                      style: TextStyle(color: AppColors.onSurfaceVariant),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 24),

              // Fare card
              Container(
                padding: const EdgeInsets.all(16),
                decoration: BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.circular(16),
                  border: Border.all(color: AppColors.outlineVariant),
                  boxShadow: [BoxShadow(color: Colors.black.withValues(alpha: 0.04), blurRadius: 12)],
                ),
                child: Row(
                  children: [
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          const Text("TOTAL FARE",
                              style: TextStyle(fontSize: 11, letterSpacing: 0.6, color: AppColors.onSurfaceVariant)),
                          const SizedBox(height: 4),
                          Text(
                            ride.fareAmount != null ? "K ${ride.fareAmount!.toStringAsFixed(2)}" : "--",
                            style: const TextStyle(fontSize: 28, fontWeight: FontWeight.bold, color: AppColors.primary),
                          ),
                        ],
                      ),
                    ),
                    Container(
                      padding: const EdgeInsets.all(10),
                      decoration: const BoxDecoration(color: AppColors.surfaceContainerLow, shape: BoxShape.circle),
                      child: const Icon(Icons.payments_outlined, color: AppColors.primary, size: 28),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 12),

              // Distance + Duration cards
              Row(
                children: [
                  Expanded(child: _StatCard(icon: Icons.social_distance,
                      label: "Distance",
                      value: ride.distanceKm != null ? "${ride.distanceKm!.toStringAsFixed(1)} km" : "--")),
                  const SizedBox(width: 12),
                  Expanded(child: _StatCard(icon: Icons.schedule,
                      label: "Duration",
                      value: _durationText)),
                ],
              ),
              const SizedBox(height: 24),

              // Rating section
              Container(
                padding: const EdgeInsets.all(16),
                decoration: BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.circular(16),
                  border: Border.all(color: AppColors.outlineVariant),
                  boxShadow: [BoxShadow(color: Colors.black.withValues(alpha: 0.04), blurRadius: 12)],
                ),
                child: _submitted ? _buildSubmittedState() : _buildRatingForm(ride),
              ),
              const SizedBox(height: 24),
            ],
          ),
        ),
      ),
    );
  }

  Widget _buildRatingForm(Ride ride) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        Text(
          "How was your ride with ${ride.riderName ?? 'your rider'}?",
          textAlign: TextAlign.center,
          style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w600),
        ),
        const SizedBox(height: 4),
        const Text(
          "Your feedback helps us maintain high safety standards.",
          textAlign: TextAlign.center,
          style: TextStyle(fontSize: 13, color: AppColors.onSurfaceVariant),
        ),
        const SizedBox(height: 16),
        Row(
          mainAxisAlignment: MainAxisAlignment.center,
          children: List.generate(5, (i) {
            final starIndex = i + 1;
            final filled = starIndex <= _selectedStars;
            return IconButton(
              onPressed: () => setState(() {
                _selectedStars = starIndex;
                _errorMessage = null;
              }),
              icon: Icon(
                filled ? Icons.star : Icons.star_border,
                color: filled ? Colors.amber : AppColors.outlineVariant,
                size: 36,
              ),
            );
          }),
        ),
        const SizedBox(height: 8),
        TextField(
          controller: _reviewController,
          maxLines: 4,
          decoration: InputDecoration(
            hintText: "Tell us about your experience...",
            filled: true,
            fillColor: AppColors.surfaceContainerLow,
            border: OutlineInputBorder(
              borderRadius: BorderRadius.circular(12),
              borderSide: BorderSide.none,
            ),
          ),
        ),
        const SizedBox(height: 12),
        Wrap(
          spacing: 8,
          runSpacing: 8,
          children: _quickTags.map((tag) => OutlinedButton(
            onPressed: () => _toggleTag(tag),
            style: OutlinedButton.styleFrom(
              foregroundColor: AppColors.onSurfaceVariant,
              side: const BorderSide(color: AppColors.outlineVariant),
              shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(24)),
            ),
            child: Text(tag, style: const TextStyle(fontSize: 12)),
          )).toList(),
        ),
        if (_errorMessage != null) ...[
          const SizedBox(height: 12),
          Text(_errorMessage!, style: const TextStyle(color: AppColors.error), textAlign: TextAlign.center),
        ],
        const SizedBox(height: 16),
        SizedBox(
          height: 52,
          child: ElevatedButton.icon(
            onPressed: _isSubmitting ? null : _submitRating,
            icon: _isSubmitting
                ? const SizedBox(width: 18, height: 18, child: CircularProgressIndicator(strokeWidth: 2, color: Colors.white))
                : const Icon(Icons.send),
            label: Text(_isSubmitting ? "Submitting..." : "Submit Rating"),
            style: ElevatedButton.styleFrom(
              backgroundColor: AppColors.primary,
              foregroundColor: Colors.white,
              shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(26)),
            ),
          ),
        ),
      ],
    );
  }

  Widget _buildSubmittedState() {
    return Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        const Icon(Icons.favorite, color: AppColors.primary, size: 40),
        const SizedBox(height: 12),
        const Text("Thanks for your feedback!", style: TextStyle(fontSize: 16, fontWeight: FontWeight.w600)),
        const SizedBox(height: 16),
        SizedBox(
          height: 48,
          child: ElevatedButton(
            onPressed: _backToHome,
            style: ElevatedButton.styleFrom(
              backgroundColor: AppColors.primary,
              foregroundColor: Colors.white,
              shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(24)),
            ),
            child: const Text("Back to Home"),
          ),
        ),
      ],
    );
  }
}

class _StatCard extends StatelessWidget {
  final IconData icon;
  final String label;
  final String value;

  const _StatCard({required this.icon, required this.label, required this.value});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: AppColors.outlineVariant),
        boxShadow: [BoxShadow(color: Colors.black.withValues(alpha: 0.04), blurRadius: 12)],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Icon(icon, color: AppColors.onSurfaceVariant),
          const SizedBox(height: 8),
          Text(label, style: const TextStyle(fontSize: 11, color: AppColors.onSurfaceVariant)),
          Text(value, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w600)),
        ],
      ),
    );
  }
}
