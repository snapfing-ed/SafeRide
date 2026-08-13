class NearbyRider {
  final String riderId;
  final String fullName;
  final double? averageRating;
  final double latitude;
  final double longitude;
  final double distanceKm;

  NearbyRider({
    required this.riderId,
    required this.fullName,
    this.averageRating,
    required this.latitude,
    required this.longitude,
    required this.distanceKm,
  });

  factory NearbyRider.fromJson(Map<String, dynamic> json) {
    return NearbyRider(
      riderId: json['riderId'] as String,
      fullName: json['fullName'] as String,
      averageRating: json['averageRating'] != null
          ? (json['averageRating'] as num).toDouble()
          : null,
      latitude: (json['latitude'] as num).toDouble(),
      longitude: (json['longitude'] as num).toDouble(),
      distanceKm: (json['distanceKm'] as num).toDouble(),
    );
  }
}
