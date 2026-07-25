class DocumentUploadResponse {
  final String documentId;
  final String documentType;
  final String originalFileName;
  final String? filePath;
  final String status; // PENDING, APPROVED, REJECTED
  final DateTime uploadedAt;

  DocumentUploadResponse({
    required this.documentId,
    required this.documentType,
    required this.originalFileName,
    this.filePath,
    required this.status,
    required this.uploadedAt,
  });

  factory DocumentUploadResponse.fromJson(Map<String, dynamic> json) => DocumentUploadResponse(
    documentId: json['documentId'] as String,
    documentType: json['documentType'] as String,
    originalFileName: json['originalFileName'] as String? ?? '',
    filePath: json['filePath'] as String?,
    status: json['status'] as String,
    uploadedAt: DateTime.parse(json['uploadedAt'] as String),
  );
}

// Matches backend Document.DocumentType .
enum SafeRideDocumentType {
  driverLicense('DRIVER_LICENSE', 'Driver\'s License'),
  vehiclePermit('VEHICLE_PERMIT', 'Vehicle Permit'),
  nationalId('NATIONAL_ID', 'National ID'),
  profilePhoto('PROFILE_PHOTO', 'Profile Photo');

  final String apiValue;
  final String displayName;
  const SafeRideDocumentType(this.apiValue, this.displayName);
}