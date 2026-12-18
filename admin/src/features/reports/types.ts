export type RideStatus = 'REQUESTED' | 'ACCEPTED' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED' | 'EXPIRED';

export interface AdminRideRecord {
  id: string;
  customerName: string;
  riderName: string | null;
  status: RideStatus;
  pickupAddress: string | null;
  dropoffAddress: string | null;
  createdAt: string;
  completedAt: string | null;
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
