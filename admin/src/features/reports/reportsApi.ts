import { apiClient } from '../../core/api/apiClient';
import type { ApiResponse } from '../../core/api/apiClient';
import type { AdminRideRecord, Page, RideStatus } from './types';

export interface FetchRidesParams {
  page?: number;
  size?: number;
  status?: RideStatus;
  from?: string;
  to?: string;
}

export async function fetchAllRides(params: FetchRidesParams = {}): Promise<Page<AdminRideRecord>> {
  const { page = 0, size = 50, status, from, to } = params;
  const res = await apiClient.get<ApiResponse<Page<AdminRideRecord>>>('/admin/rides', {
    params: {
      page,
      size,
      ...(status ? { status } : {}),
      ...(from ? { from } : {}),
      ...(to ? { to } : {}),
    },
  });
  return res.data.data;
}
