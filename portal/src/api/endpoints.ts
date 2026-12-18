// Verified against the backend controllers (RiderController, VehicleController, AuthController).
export const endpoints = {
  register: '/auth/register',
  riderRegister: '/rider/register',
  riderVehicles: '/rider/vehicles',
  riderDocumentUpload: '/rider/documents/upload',
  health: '/health',
} as const;

// Matches Document.DocumentType on the backend.
export const documentTypes = {
  driverLicense: 'DRIVER_LICENSE',
  vehiclePermit: 'VEHICLE_PERMIT',
  nationalId: 'NATIONAL_ID',
  profilePhoto: 'PROFILE_PHOTO',
} as const;

export type DocumentType = (typeof documentTypes)[keyof typeof documentTypes];

export const uploadLimits = {
  // Backend FileStorageService: 10 MB and these MIME types.
  maxBytes: 10 * 1024 * 1024,
  // Spring's default multipart limit is 1 MB unless configured; compress images below this.
  safeBytes: 900 * 1024,
  acceptedTypes: ['image/jpeg', 'image/png', 'image/webp', 'application/pdf'],
} as const;