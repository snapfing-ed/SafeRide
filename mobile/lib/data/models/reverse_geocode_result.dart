class ReverseGeocodeResult {
  final String? formattedAddress;
  final double latitude;
  final double longitude;

  ReverseGeocodeResult({
    this.formattedAddress,
    required this.latitude,
    required this.longitude,
  });

  factory ReverseGeocodeResult.fromJson(Map<String, dynamic> json) => ReverseGeocodeResult(
    formattedAddress: json["formattedAddress"] as String?,
    latitude: (json["latitude"] as num).toDouble(),
    longitude: (json["longitude"] as num).toDouble(),
  );
}
