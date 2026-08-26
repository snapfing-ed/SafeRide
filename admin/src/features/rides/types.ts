export type RideStatus = 'REQUESTED' | 'ACCEPTED' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED' | 'EXPIRED';

export interface ActiveRide {
  id: string;
  customerId: string;
  customerName: string;
  riderId: string | null;
  riderName: string | null;
  riderPhoneNumber: string | null;
  status: RideStatus;
  pickupLatitude: number;
  pickupLongitude: number;
  pickupAddress: string | null;
  dropoffLatitude: number | null;
  dropoffLongitude: number | null;
  dropoffAddress: string | null;
  createdAt: string;
  startedAt: string | null;
}
