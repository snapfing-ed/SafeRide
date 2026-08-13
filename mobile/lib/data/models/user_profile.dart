class UserProfile {
  final String id;
  final String firstName;
  final String lastName;
  final String email;
  final String? phoneNumber;
  final String? emergencyContactName;
  final String? emergencyContactPhone;
  final String role;
  final int totalRides;
  final String? profilePhotoUrl;

  UserProfile({
    required this.id,
    required this.firstName,
    required this.lastName,
    required this.email,
    this.phoneNumber,
    this.emergencyContactName,
    this.emergencyContactPhone,
    required this.role,
    this.totalRides = 0,
    this.profilePhotoUrl,
  });

  factory UserProfile.fromJson(Map<String, dynamic> json) => UserProfile(
    id: json['id'] as String,
    firstName: json['firstName'] as String,
    lastName: json['lastName'] as String,
    email: json['email'] as String,
    phoneNumber: json['phoneNumber'] as String?,
    emergencyContactName: json['emergencyContactName'] as String?,
    emergencyContactPhone: json['emergencyContactPhone'] as String?,
    role: json['role'] as String,
    totalRides: (json['totalRides'] as num?)?.toInt() ?? 0,
    profilePhotoUrl: json['profilePhotoUrl'] as String?,
  );
}
