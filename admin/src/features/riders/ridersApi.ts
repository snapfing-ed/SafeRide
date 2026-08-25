import { apiClient } from '../../core/api/apiClient';
import type { ApiResponse } from '../../core/api/apiClient';
import type { AdminRiderSummary, AdminRiderDetail, Page } from './types';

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

// Fetch a document as an authenticated blob and return an object URL.
// FileController requires a Bearer token, which a plain <img src> can't send.
export async function fetchDocumentBlobUrl(fileUrl: string): Promise<string> {
  // fileUrl from the backend may be an absolute path like "/api/v1/files/xyz"
  // or already relative — apiClient's baseURL already includes /api/v1, so
  // strip a leading "/api/v1" if present to avoid duplicating it.
  const path = fileUrl.replace(/^\/api\/v1/, '');
  const res = await apiClient.get(path, { responseType: 'blob' });
  return URL.createObjectURL(res.data);
}

