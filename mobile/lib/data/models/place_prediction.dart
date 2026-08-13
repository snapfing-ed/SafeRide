class PlacePrediction {
  final String placeId;
  final String description;

  PlacePrediction({required this.placeId, required this.description});

  factory PlacePrediction.fromJson(Map<String, dynamic> json) => PlacePrediction(
    placeId: json['placeId'] as String,
    description: json['description'] as String,
  );
}
