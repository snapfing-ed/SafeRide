class RiderProfile {
  final String id;
  final String userId;
  final String email;
  final String fullName;
  final String licenseNumber;
  final String verificationStatus; // PENDING, APPROVED, REJECTED, SUSPENDED
  final String? rejectionReason;
  final bool online;
  final double? averageRating;
  final int totalRides;
  final DateTime createdAt;

  RiderProfile({
    required this.id,
    required this.userId,
    required this.email,
    required this.fullName,
    required this.licenseNumber,
    required this.verificationStatus,
    this.rejectionReason,
    required this.online,
    this.averageRating,
    required this.totalRides,
    required this.createdAt,
  });

  factory RiderProfile.fromJson(Map<String, dynamic> json) => RiderProfile(
    id: json['id'] as String,
    userId: json['userId'] as String,
    email: json['email'] as String,
    fullName: json['fullName'] as String,
    licenseNumber: json['licenseNumber'] as String,
    verificationStatus: json['verificationStatus'] as String,
    rejectionReason: json['rejectionReason'] as String?,
    online: json['online'] as bool? ?? false,
    averageRating: (json['averageRating'] as num?)?.toDouble(),
    totalRides: json['totalRides'] as int? ?? 0,
    createdAt: DateTime.parse(json['createdAt'] as String),
  );
}