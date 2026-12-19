export type VerificationStatus = 'BASIC_PENDING' | 'ONBOARDING' | 'PENDING' | 'APPROVED' | 'REJECTED' | 'SUSPENDED';

export interface AdminRiderSummary {
  riderId: string;
  fullName: string;
  email: string;
  licenseNumber: string | null;
  verificationStatus: VerificationStatus;
  submittedAt: string;
  averageRating: number;
  totalRides: number;
}

export interface DocumentSummary {
  documentId: string;
  documentType: string;
  fileUrl: string;
  status: string;
}

export interface AdminRiderDetail {
  riderId: string;
  fullName: string;
  email: string;
  phoneNumber: string;
  licenseNumber: string | null;
  verificationStatus: VerificationStatus;
  rejectionReason: string | null;
  documents: DocumentSummary[];
  vehicleMake: string | null;
  vehicleModel: string | null;
  vehicleYear: number | null;
  vehicleColor: string | null;
  vehiclePlateNumber: string | null;
  vehiclePhotoUrl: string | null;
}

export type RideStatus = 'REQUESTED' | 'ACCEPTED' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED' | 'EXPIRED';

export interface RideHistoryItem {
  id: string;
  customerName: string;
  status: RideStatus;
  pickupAddress: string | null;
  dropoffAddress: string | null;
  cancellationReason: string | null;
  startedAt: string | null;
  completedAt: string | null;
  createdAt: string;
  fareAmount: number | null;
  distanceKm: number | null;
}

export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

