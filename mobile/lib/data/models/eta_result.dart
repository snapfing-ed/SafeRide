class EtaResult {
  final int distanceMeters;
  final String distanceText;
  final int durationSeconds;
  final String durationText;

  EtaResult({
    required this.distanceMeters,
    required this.distanceText,
    required this.durationSeconds,
    required this.durationText,
  });

  factory EtaResult.fromJson(Map<String, dynamic> json) => EtaResult(
    distanceMeters: json["distanceMeters"] as int,
    distanceText: json["distanceText"] as String,
    durationSeconds: json["durationSeconds"] as int,
    durationText: json["durationText"] as String,
  );
}
