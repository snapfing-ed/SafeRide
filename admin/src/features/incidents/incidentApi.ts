import { apiClient } from '../../core/api/apiClient';
import type { ApiResponse } from '../../core/api/apiClient';
import type { IncidentReport, IncidentStatus, Page } from './types';

export async function fetchIncidents(
  page = 0,
  size = 20,
  status?: IncidentStatus
): Promise<Page<IncidentReport>> {
  const res = await apiClient.get<ApiResponse<Page<IncidentReport>>>(
    '/admin/incidents',
    { params: { page, size, ...(status ? { status } : {}) } }
  );
  return res.data.data;
}

export async function fetchIncidentDetail(id: string): Promise<IncidentReport> {
  const res = await apiClient.get<ApiResponse<IncidentReport>>(`/admin/incidents/${id}`);
  return res.data.data;
}

export async function createIncident(
  payload: Partial<IncidentReport> & { description: string; incidentType: string }
): Promise<IncidentReport> {
  const res = await apiClient.post<ApiResponse<IncidentReport>>('/admin/incidents', payload);
  return res.data.data;
}

export async function updateIncidentStatus(
  id: string,
  status: IncidentStatus,
  resolutionNotes?: string
): Promise<IncidentReport> {
  const res = await apiClient.patch<ApiResponse<IncidentReport>>(
    `/admin/incidents/${id}/status`,
    null,
    { params: { status, resolutionNotes } }
  );
  return res.data.data;
}

export async function assignIncident(id: string, assignToUserId: string): Promise<IncidentReport> {
  const res = await apiClient.post<ApiResponse<IncidentReport>>(
    `/admin/incidents/${id}/assign`,
    null,
    { params: { assignToUserId } }
  );
  return res.data.data;
}
