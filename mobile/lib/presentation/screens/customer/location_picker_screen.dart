import "dart:async";
import "package:flutter/material.dart";
import "package:google_maps_flutter/google_maps_flutter.dart";
import "../../../core/theme/app_theme.dart";
import "../../../data/models/picked_location.dart";
import "../../../data/models/place_prediction.dart";
import "../../../data/services/places_service.dart";
import "../../widgets/map_controls.dart";

/// Combined map + search location picker. Two ways to pick a spot:
/// 1. Drag the map -- a fixed center pin stays put while the map pans
///    underneath; on idle, the coordinate under the pin is reverse
///    geocoded into an address shown in the bottom card.
/// 2. Type in the search bar -- autocomplete results, tap one, map
///    recenters there (same bottom card, same confirm flow either way).
class LocationPickerScreen extends StatefulWidget {
  final String title;
  final LatLng initialPosition;
  final PlacesService? placesService;

  const LocationPickerScreen({
    super.key,
    required this.initialPosition,
    this.title = "Where to?",
    this.placesService,
  });

  @override
  State<LocationPickerScreen> createState() => _LocationPickerScreenState();
}

class _LocationPickerScreenState extends State<LocationPickerScreen> {
  late final PlacesService _placesService;
  late final String _sessionToken;
  final _searchController = TextEditingController();
  Timer? _searchDebounce;

  GoogleMapController? _mapController;
  late LatLng _cameraTarget;
  bool _suppressNextIdle = false;

  List<PlacePrediction> _predictions = [];
  bool _isSearching = false;
  bool _showPredictions = false;

  String? _resolvedAddress;
  bool _isResolvingAddress = true;
  String? _errorMessage;

  static const _searchDebounceDuration = Duration(milliseconds: 300);

  @override
  void initState() {
    super.initState();
    _placesService = widget.placesService ?? PlacesService();
    _sessionToken = PlacesService.newSessionToken();
    _cameraTarget = widget.initialPosition;
    _resolveAddressFor(_cameraTarget);
  }

  @override
  void dispose() {
    _searchDebounce?.cancel();
    _searchController.dispose();
    super.dispose();
  }

  Future<void> _resolveAddressFor(LatLng position) async {
    setState(() {
      _isResolvingAddress = true;
      _errorMessage = null;
    });
    try {
      final result = await _placesService.reverseGeocode(
        lat: position.latitude,
        lng: position.longitude,
      );
      if (!mounted) return;
      setState(() {
        _resolvedAddress = result.formattedAddress ?? "Selected location";
        _isResolvingAddress = false;
      });
    } on PlacesServiceException catch (e) {
      if (!mounted) return;
      setState(() {
        _errorMessage = e.message;
        _isResolvingAddress = false;
      });
    }
  }

  void _onCameraMove(CameraPosition position) {
    _cameraTarget = position.target;
  }

  void _onCameraIdle() {
    if (_suppressNextIdle) {
      _suppressNextIdle = false;
      return;
    }
    _resolveAddressFor(_cameraTarget);
  }

  void _onSearchChanged(String input) {
    _searchDebounce?.cancel();
    _searchDebounce = Timer(_searchDebounceDuration, () => _runSearch(input));
  }

  Future<void> _runSearch(String input) async {
    if (input.trim().isEmpty) {
      setState(() {
        _predictions = [];
        _showPredictions = false;
      });
      return;
    }
    setState(() {
      _isSearching = true;
      _showPredictions = true;
    });
    try {
      final results = await _placesService.autocomplete(
        input: input,
        sessionToken: _sessionToken,
        lat: widget.initialPosition.latitude,
        lng: widget.initialPosition.longitude,
      );
      if (!mounted) return;
      setState(() {
        _predictions = results;
        _isSearching = false;
      });
    } on PlacesServiceException catch (e) {
      if (!mounted) return;
      setState(() {
        _errorMessage = e.message;
        _isSearching = false;
      });
    }
  }

  Future<void> _selectPrediction(PlacePrediction prediction) async {
    setState(() {
      _showPredictions = false;
      _isResolvingAddress = true;
    });
    _searchController.clear();
    try {
      final details = await _placesService.details(
        placeId: prediction.placeId,
        sessionToken: _sessionToken,
      );
      if (!mounted) return;
      if (details.latitude == null || details.longitude == null) {
        setState(() {
          _isResolvingAddress = false;
          _errorMessage = "Could not get coordinates for that location. Try another.";
        });
        return;
      }
      final target = LatLng(details.latitude!, details.longitude!);
      _cameraTarget = target;
      _suppressNextIdle = true;
      await _mapController?.animateCamera(CameraUpdate.newLatLngZoom(target, 16));
      if (!mounted) return;
      setState(() {
        _resolvedAddress = details.formattedAddress ?? prediction.description;
        _isResolvingAddress = false;
      });
    } on PlacesServiceException catch (e) {
      if (!mounted) return;
      setState(() {
        _isResolvingAddress = false;
        _errorMessage = e.message;
      });
    }
  }

  void _confirm() {
    if (_resolvedAddress == null) return;
    Navigator.of(context).pop(PickedLocation(
      address: _resolvedAddress!,
      latitude: _cameraTarget.latitude,
      longitude: _cameraTarget.longitude,
    ));
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: Stack(
        children: [
          GoogleMap(
            initialCameraPosition: CameraPosition(target: widget.initialPosition, zoom: 15),
            onMapCreated: (controller) => _mapController = controller,
            onCameraMove: _onCameraMove,
            onCameraIdle: _onCameraIdle,
            myLocationEnabled: true,
            myLocationButtonEnabled: false,
            zoomControlsEnabled: false,
            zoomGesturesEnabled: true,
          ),

          // Fixed center pin -- map pans underneath this, pin never moves.
          const Center(
            child: Padding(
              padding: EdgeInsets.only(bottom: 36),
              child: Icon(Icons.location_pin, size: 44, color: AppColors.primary),
            ),
          ),

          // Top bar: back button + search field.
          SafeArea(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                children: [
                  Row(
                    children: [
                      Material(
                        color: Colors.white,
                        shape: const CircleBorder(),
                        elevation: 3,
                        child: InkWell(
                          customBorder: const CircleBorder(),
                          onTap: () => Navigator.of(context).pop(),
                          child: const Padding(
                            padding: EdgeInsets.all(10),
                            child: Icon(Icons.arrow_back, color: AppColors.primary),
                          ),
                        ),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: Material(
                          color: Colors.white,
                          borderRadius: BorderRadius.circular(12),
                          elevation: 3,
                          child: TextField(
                            controller: _searchController,
                            onChanged: _onSearchChanged,
                            decoration: InputDecoration(
                              hintText: widget.title,
                              prefixIcon: const Icon(Icons.search, color: AppColors.primary),
                              suffixIcon: _isSearching
                                  ? const Padding(
                                      padding: EdgeInsets.all(12),
                                      child: SizedBox(
                                        width: 16, height: 16,
                                        child: CircularProgressIndicator(strokeWidth: 2),
                                      ),
                                    )
                                  : null,
                              border: OutlineInputBorder(
                                borderRadius: BorderRadius.circular(12),
                                borderSide: BorderSide.none,
                              ),
                              filled: true,
                              fillColor: Colors.white,
                            ),
                          ),
                        ),
                      ),
                    ],
                  ),
                  if (_showPredictions)
                    Container(
                      margin: const EdgeInsets.only(top: 8),
                      constraints: const BoxConstraints(maxHeight: 260),
                      decoration: BoxDecoration(
                        color: Colors.white,
                        borderRadius: BorderRadius.circular(12),
                        boxShadow: [BoxShadow(color: Colors.black.withValues(alpha: 0.1), blurRadius: 12)],
                      ),
                      child: ListView.builder(
                        shrinkWrap: true,
                        itemCount: _predictions.length,
                        itemBuilder: (context, index) {
                          final prediction = _predictions[index];
                          return ListTile(
                            leading: const Icon(Icons.location_on_outlined, color: AppColors.onSurfaceVariant),
                            title: Text(prediction.description),
                            onTap: () => _selectPrediction(prediction),
                          );
                        },
                      ),
                    ),
                ],
              ),
            ),
          ),

          // Custom zoom/locate controls, positioned above the bottom card.
          Positioned(
            right: 16,
            bottom: 220,
            child: MapControls(
              controller: _mapController,
              onLocatePressed: () {
                _suppressNextIdle = false;
                _mapController?.animateCamera(CameraUpdate.newLatLng(widget.initialPosition));
              },
            ),
          ),

          // Bottom address card + confirm button.
          Positioned(
            left: 0, right: 0, bottom: 0,
            child: SafeArea(
              child: Container(
                margin: const EdgeInsets.all(16),
                padding: const EdgeInsets.all(16),
                decoration: BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.circular(16),
                  boxShadow: [BoxShadow(color: Colors.black.withValues(alpha: 0.1), blurRadius: 16)],
                ),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    if (_errorMessage != null)
                      Padding(
                        padding: const EdgeInsets.only(bottom: 8),
                        child: Text(_errorMessage!, style: const TextStyle(color: AppColors.error)),
                      ),
                    Row(
                      children: [
                        const Icon(Icons.location_on, color: AppColors.primary),
                        const SizedBox(width: 8),
                        Expanded(
                          child: _isResolvingAddress
                              ? const Text("Finding address...", style: TextStyle(color: AppColors.onSurfaceVariant))
                              : Text(
                                  _resolvedAddress ?? "Move the map to select a location",
                                  style: const TextStyle(fontWeight: FontWeight.w600),
                                ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 12),
                    SizedBox(
                      height: 48,
                      child: ElevatedButton(
                        onPressed: (_isResolvingAddress || _resolvedAddress == null) ? null : _confirm,
                        style: ElevatedButton.styleFrom(
                          backgroundColor: AppColors.primary,
                          foregroundColor: Colors.white,
                          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(24)),
                        ),
                        child: const Text("Confirm this location", style: TextStyle(fontWeight: FontWeight.bold)),
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}
