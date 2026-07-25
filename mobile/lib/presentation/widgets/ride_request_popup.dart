import 'dart:async';
import 'package:flutter/material.dart';
import '../../data/models/ride.dart';

class _PopupColors {
  static const primary = Color(0xFF006139);
  static const error = Color(0xFFBA1A1A);
  static const surfaceContainer = Color(0xFFE5EEFF);
  static const outlineVariant = Color(0xFFBECABE);
  static const onSurfaceVariant = Color(0xFF3F4941);
}

const _kResponseWindowSeconds = 18;

/// Returns true if accepted, false if rejected or the countdown expired.
Future<bool> showRideRequestPopup(BuildContext context, RideRequestEvent event) async {
  final result = await showDialog<bool>(
    context: context,
    barrierDismissible: false,
    builder: (context) => _RideRequestDialog(event: event),
  );
  return result ?? false;
}

class _RideRequestDialog extends StatefulWidget {
  final RideRequestEvent event;
  const _RideRequestDialog({required this.event});

  @override
  State<_RideRequestDialog> createState() => _RideRequestDialogState();
}

class _RideRequestDialogState extends State<_RideRequestDialog> {
  int _secondsLeft = _kResponseWindowSeconds;
  Timer? _timer;

  @override
  void initState() {
    super.initState();
    _timer = Timer.periodic(const Duration(seconds: 1), (_) {
      if (_secondsLeft <= 1) {
        _timer?.cancel();
        if (mounted) Navigator.of(context).pop(false); // auto-decline on timeout
      } else {
        setState(() => _secondsLeft--);
      }
    });
  }

  @override
  void dispose() {
    _timer?.cancel();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final urgent = _secondsLeft <= 5;
    final progress = _secondsLeft / _kResponseWindowSeconds;

    return Dialog(
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(24)),
      child: Padding(
        padding: const EdgeInsets.fromLTRB(24, 28, 24, 20),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            SizedBox(
              width: 64,
              height: 64,
              child: Stack(
                alignment: Alignment.center,
                children: [
                  SizedBox(
                    width: 64,
                    height: 64,
                    child: CircularProgressIndicator(
                      value: progress,
                      strokeWidth: 5,
                      backgroundColor: _PopupColors.surfaceContainer,
                      valueColor: AlwaysStoppedAnimation(urgent ? _PopupColors.error : _PopupColors.primary),
                    ),
                  ),
                  Text(
                    '0:${_secondsLeft.toString().padLeft(2, '0')}',
                    style: TextStyle(
                      fontWeight: FontWeight.bold,
                      color: urgent ? _PopupColors.error : _PopupColors.primary,
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 16),
            const Text(
              'New Ride Request!',
              style: TextStyle(fontSize: 22, fontWeight: FontWeight.bold, color: _PopupColors.primary),
              textAlign: TextAlign.center,
            ),
            const SizedBox(height: 20),
            _routeRow('Pickup', widget.event.pickupAddress ?? 'Location shared'),
            const SizedBox(height: 10),
            _routeRow('Dropoff', widget.event.dropoffAddress ?? 'Not specified'),
            const SizedBox(height: 24),
            SizedBox(
              width: double.infinity,
              height: 52,
              child: ElevatedButton.icon(
                onPressed: () => Navigator.of(context).pop(true),
                style: ElevatedButton.styleFrom(
                  backgroundColor: _PopupColors.primary,
                  foregroundColor: Colors.white,
                  shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(26)),
                ),
                icon: const Icon(Icons.check_circle),
                label: const Text('Accept Ride', style: TextStyle(fontSize: 16, fontWeight: FontWeight.w600)),
              ),
            ),
            const SizedBox(height: 8),
            SizedBox(
              width: double.infinity,
              height: 52,
              child: OutlinedButton(
                onPressed: () => Navigator.of(context).pop(false),
                style: OutlinedButton.styleFrom(
                  foregroundColor: _PopupColors.error,
                  side: const BorderSide(color: _PopupColors.outlineVariant, width: 2),
                  shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(26)),
                ),
                child: const Text('Decline', style: TextStyle(fontSize: 16, fontWeight: FontWeight.w600)),
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _routeRow(String label, String address) {
    return Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        SizedBox(
          width: 64,
          child: Text(label, style: const TextStyle(fontSize: 12, color: _PopupColors.onSurfaceVariant)),
        ),
        Expanded(
          child: Text(address, style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w600)),
        ),
      ],
    );
  }
}