class FareEstimate {
  final double distanceKm;
  final double estimatedFare;

  FareEstimate({required this.distanceKm, required this.estimatedFare});

  factory FareEstimate.fromJson(Map<String, dynamic> json) => FareEstimate(
    distanceKm: (json['distanceKm'] as num).toDouble(),
    estimatedFare: (json['estimatedFare'] as num).toDouble(),
  );
}
