class PlaceDetails {
  final String placeId;
  final String? name;
  final String? formattedAddress;
  final double? latitude;
  final double? longitude;

  PlaceDetails({
    required this.placeId,
    this.name,
    this.formattedAddress,
    this.latitude,
    this.longitude,
  });

  factory PlaceDetails.fromJson(Map<String, dynamic> json) => PlaceDetails(
    placeId: json['placeId'] as String,
    name: json['name'] as String?,
    formattedAddress: json['formattedAddress'] as String?,
    latitude: (json['latitude'] as num?)?.toDouble(),
    longitude: (json['longitude'] as num?)?.toDouble(),
  );
}
