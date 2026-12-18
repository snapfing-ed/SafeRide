import { apiClient } from '../../core/api/apiClient';
import type { ApiResponse } from '../../core/api/apiClient';
import type { ActiveRide } from './types';

export async function fetchActiveRides(): Promise<ActiveRide[]> {
  const res = await apiClient.get<ApiResponse<ActiveRide[]>>('/admin/rides/active');
  return res.data.data;
}
