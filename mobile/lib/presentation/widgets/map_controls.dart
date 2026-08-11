import "package:flutter/material.dart";
import "package:google_maps_flutter/google_maps_flutter.dart";
import "../../core/theme/app_theme.dart";

/// Replaces GoogleMap's native zoomControlsEnabled/myLocationButtonEnabled
/// buttons -- Flutter can't reposition those (they're native Android
/// views), so this stack gives pixel-perfect control instead: locate
/// button sits above zoom in/out, all bottom-right.
class MapControls extends StatelessWidget {
  final GoogleMapController? controller;
  final VoidCallback onLocatePressed;

  const MapControls({
    super.key,
    required this.controller,
    required this.onLocatePressed,
  });

  @override
  Widget build(BuildContext context) {
    return Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        _circleButton(icon: Icons.my_location, onTap: onLocatePressed),
        const SizedBox(height: 12),
        _circleButton(
          icon: Icons.add,
          onTap: () => controller?.animateCamera(CameraUpdate.zoomIn()),
        ),
        const SizedBox(height: 4),
        _circleButton(
          icon: Icons.remove,
          onTap: () => controller?.animateCamera(CameraUpdate.zoomOut()),
        ),
      ],
    );
  }

  Widget _circleButton({required IconData icon, required VoidCallback onTap}) {
    return Material(
      color: Colors.white,
      shape: const CircleBorder(),
      elevation: 3,
      child: InkWell(
        customBorder: const CircleBorder(),
        onTap: onTap,
        child: Padding(
          padding: const EdgeInsets.all(10),
          child: Icon(icon, color: AppColors.primary, size: 22),
        ),
      ),
    );
  }
}
