export interface RideTrendPoint {
  day: string;
  rideCount: number;
  revenue: number;
}

export interface RegistrationTrendPoint {
  weekLabel: string;
  riderCount: number;
  customerCount: number;
}

export type VerificationStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'SUSPENDED';

export interface RiderStatusCount {
  status: VerificationStatus;
  count: number;
}

export interface RiderHotspot {
  riderId: string;
  fullName: string;
  latitude: number;
  longitude: number;
  online: boolean;
}
