import { apiClient } from '../../core/api/apiClient';
import type { ApiResponse } from '../../core/api/apiClient';
import type { AdminRiderSummary, AdminRiderDetail, RideHistoryItem, Page } from './types';

export async function fetchPendingRiders(page: number, size = 20): Promise<Page<AdminRiderSummary>> {
  const res = await apiClient.get<ApiResponse<Page<AdminRiderSummary>>>(
    '/admin/riders/pending',
    { params: { page, size } }
  );
  return res.data.data;
}

export async function fetchAllRiders(
  page: number,
  size = 20,
  status?: string
): Promise<Page<AdminRiderSummary>> {
  const res = await apiClient.get<ApiResponse<Page<AdminRiderSummary>>>(
    '/admin/riders',
    { params: { page, size, ...(status ? { status } : {}) } }
  );
  return res.data.data;
}

export async function fetchRiderDetail(riderId: string): Promise<AdminRiderDetail> {
  const res = await apiClient.get<ApiResponse<AdminRiderDetail>>(`/admin/riders/${riderId}`);
  return res.data.data;
}

export async function fetchRiderRideHistory(riderId: string, page: number, size = 10): Promise<Page<RideHistoryItem>> {
  const res = await apiClient.get<ApiResponse<Page<RideHistoryItem>>>(
    `/admin/riders/${riderId}/rides`,
    { params: { page, size } }
  );
  return res.data.data;
}

export async function approveRider(riderId: string): Promise<void> {
  await apiClient.post(`/admin/riders/${riderId}/approve`);
}

export async function rejectRider(riderId: string, reason: string): Promise<void> {
  await apiClient.post(`/admin/riders/${riderId}/reject`, { reason });
}

export async function suspendRider(riderId: string, reason: string): Promise<void> {
  await apiClient.post(`/admin/riders/${riderId}/suspend`, { reason });
}

export async function activateRider(riderId: string): Promise<void> {
  await apiClient.post(`/admin/riders/${riderId}/activate`);
}

/**
 * Fetch a document as an authenticated blob and return an object URL.
 *
 * fileUrl from the backend is a BARE relative path (e.g.
 * "licenses/3cad88b2-....jpg") -- it is NOT prefixed with /api/v1 or
 * /files/ at all. FileController serves these at GET /api/v1/files/**,
 * so we build that exact path ourselves rather than trying to strip a
 * prefix that was never there. A plain <img src> can't be used here
 * regardless, since /api/v1/files/** requires a Bearer token.
 */
export async function fetchDocumentBlobUrl(fileUrl: string): Promise<string> {
  const res = await apiClient.get(`/files/${fileUrl}`, { responseType: 'blob' });
  return URL.createObjectURL(res.data);
}
