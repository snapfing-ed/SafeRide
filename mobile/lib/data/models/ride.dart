enum RideStatus { REQUESTED, ACCEPTED, IN_PROGRESS, COMPLETED, CANCELLED }

RideStatus rideStatusFromString(String value) => RideStatus.values.firstWhere(
      (e) => e.name == value,
  orElse: () => RideStatus.REQUESTED,
);

enum CancelledBy { CUSTOMER, RIDER, ADMIN }

CancelledBy? cancelledByFromString(String? value) {
  if (value == null) return null;
  return CancelledBy.values.firstWhere(
        (e) => e.name == value,
    orElse: () => CancelledBy.ADMIN,
  );
}

/// Mirrors the backend's RideResponse DTO exactly (field names match Jackson's
/// default camelCase serialization of the Java getters).
class Ride {
  final String id;
  final String customerId;
  final String customerName;
  final String? riderId;
  final String? riderName;
  final String? riderPhoneNumber;
  final String? vehicleId;
  final RideStatus status;

  final double pickupLatitude;
  final double pickupLongitude;
  final String? pickupAddress;

  final double? dropoffLatitude;
  final double? dropoffLongitude;
  final String? dropoffAddress;

  final String? cancellationReason;
  final CancelledBy? cancelledBy;

  final DateTime? startedAt;
  final DateTime? completedAt;
  final DateTime createdAt;

  final double? fareAmount;
  final double? distanceKm;

  // Only populated by GET /rides/{id} (Trip Details). List/history-style
  // endpoints leave these null -- see RideResponse.from(ride, vehicle)
  // javadoc on the backend for why enrichment is opt-in per call site.
  final String? vehicleMake;
  final String? vehicleModel;
  final String? vehiclePlateNumber;
  final String? vehicleColor;
  final String? vehiclePhotoUrl;

  Ride({
    required this.id,
    required this.customerId,
    required this.customerName,
    this.riderId,
    this.riderName,
    this.riderPhoneNumber,
    this.vehicleId,
    required this.status,
    required this.pickupLatitude,
    required this.pickupLongitude,
    this.pickupAddress,
    this.dropoffLatitude,
    this.dropoffLongitude,
    this.dropoffAddress,
    this.cancellationReason,
    this.cancelledBy,
    this.startedAt,
    this.completedAt,
    required this.createdAt,
    this.fareAmount,
    this.distanceKm,
    this.vehicleMake,
    this.vehicleModel,
    this.vehiclePlateNumber,
    this.vehicleColor,
    this.vehiclePhotoUrl,
  });

  factory Ride.fromJson(Map<String, dynamic> json) => Ride(
    id: json['id'] as String,
    customerId: json['customerId'] as String,
    customerName: json['customerName'] as String,
    riderId: json['riderId'] as String?,
    riderName: json['riderName'] as String?,
    riderPhoneNumber: json['riderPhoneNumber'] as String?,
    vehicleId: json['vehicleId'] as String?,
    status: rideStatusFromString(json['status'] as String),
    pickupLatitude: (json['pickupLatitude'] as num).toDouble(),
    pickupLongitude: (json['pickupLongitude'] as num).toDouble(),
    pickupAddress: json['pickupAddress'] as String?,
    dropoffLatitude: (json['dropoffLatitude'] as num?)?.toDouble(),
    dropoffLongitude: (json['dropoffLongitude'] as num?)?.toDouble(),
    dropoffAddress: json['dropoffAddress'] as String?,
    cancellationReason: json['cancellationReason'] as String?,
    cancelledBy: cancelledByFromString(json['cancelledBy'] as String?),
    startedAt: json['startedAt'] != null ? DateTime.parse(json['startedAt'] as String) : null,
    completedAt: json['completedAt'] != null ? DateTime.parse(json['completedAt'] as String) : null,
    createdAt: DateTime.parse(json['createdAt'] as String),
    fareAmount: (json['fareAmount'] as num?)?.toDouble(),
    distanceKm: (json['distanceKm'] as num?)?.toDouble(),
    vehicleMake: json['vehicleMake'] as String?,
    vehicleModel: json['vehicleModel'] as String?,
    vehiclePlateNumber: json['vehiclePlateNumber'] as String?,
    vehicleColor: json['vehicleColor'] as String?,
    vehiclePhotoUrl: json['vehiclePhotoUrl'] as String?,
  );
}

/// Slimmer shape broadcast on /topic/riders/{userId}/requests -- deliberately
/// omits customer name/contact (backend doesn't reveal that until accept
/// succeeds; see NewRideRequestEvent's javadoc).
class RideRequestEvent {
  final String rideId;
  final double pickupLatitude;
  final double pickupLongitude;
  final String? pickupAddress;
  final String? dropoffAddress;
  final DateTime requestedAt;

  RideRequestEvent({
    required this.rideId,
    required this.pickupLatitude,
    required this.pickupLongitude,
    this.pickupAddress,
    this.dropoffAddress,
    required this.requestedAt,
  });

  factory RideRequestEvent.fromJson(Map<String, dynamic> json) => RideRequestEvent(
    rideId: json['rideId'] as String,
    pickupLatitude: (json['pickupLatitude'] as num).toDouble(),
    pickupLongitude: (json['pickupLongitude'] as num).toDouble(),
    pickupAddress: json['pickupAddress'] as String?,
    dropoffAddress: json['dropoffAddress'] as String?,
    requestedAt: DateTime.parse(json['requestedAt'] as String),
  );
}
