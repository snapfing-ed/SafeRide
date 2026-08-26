export type VerificationStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'SUSPENDED';

export interface AdminRiderSummary {
  riderId: string;
  fullName: string;
  email: string;
  licenseNumber: string;
  verificationStatus: VerificationStatus;
  submittedAt: string;
}

export interface DocumentSummary {
  documentId: string;
  documentType: string;
  fileUrl: string;
  status: string;
}

export interface AdminVehicle {
  id: string;
  make: string;
  model: string;
  color: string;
  plateNumber: string;
  photoUrl?: string | null;
}

export interface AdminRiderDetail {
  riderId: string;
  fullName: string;
  email: string;
  phoneNumber: string;
  licenseNumber: string;
  verificationStatus: VerificationStatus;
  rejectionReason: string | null;
  vehicles: AdminVehicle[];
  documents: DocumentSummary[];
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
