import { apiClient } from '../../core/api/apiClient';
import type { ApiResponse } from '../../core/api/apiClient';
import type {
  RideTrendPoint,
  RegistrationTrendPoint,
  RiderStatusCount,
  RiderHotspot,
} from './types';

export async function fetchRideTrends(days = 30): Promise<RideTrendPoint[]> {
  const res = await apiClient.get<ApiResponse<RideTrendPoint[]>>(
    '/admin/analytics/rides',
    { params: { days } }
  );
  return res.data.data;
}

export async function fetchRegistrationTrends(weeks = 8): Promise<RegistrationTrendPoint[]> {
  const res = await apiClient.get<ApiResponse<RegistrationTrendPoint[]>>(
    '/admin/analytics/registrations',
    { params: { weeks } }
  );
  return res.data.data;
}

export async function fetchRiderStatusCounts(): Promise<RiderStatusCount[]> {
  const res = await apiClient.get<ApiResponse<RiderStatusCount[]>>(
    '/admin/analytics/rider-status'
  );
  return res.data.data;
}

export async function fetchRiderHotspots(): Promise<RiderHotspot[]> {
  const res = await apiClient.get<ApiResponse<RiderHotspot[]>>(
    '/admin/analytics/hotspots'
  );
  return res.data.data;
}
