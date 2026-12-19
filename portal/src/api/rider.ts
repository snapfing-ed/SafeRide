import { request } from './client';
import { documentTypes, endpoints, type DocumentType } from './endpoints';
import { normalizePhone } from '../lib/validation';

export interface VehicleDetails {
  plateNumber: string;
  make: string;
  model: string;
  year: number;
  color: string;
}

export interface RiderApplication {
  firstName: string;
  lastName: string;
  email: string;
  phoneNumber: string;
  password: string;
  licenseNumber: string;
  vehicle: VehicleDetails;
  driverLicense: File;
  nationalId: File | null;
  vehiclePermit: File | null;
}

interface AuthData {
  accessToken: string;
  refreshToken: string;
  user: { id: string; email: string; fullName: string; role: string };
}

export type ApplicationStep = 'account' | 'rider' | 'vehicle' | 'documents';

export const stepLabels: Record<ApplicationStep, string> = {
  account: 'Creating your account',
  rider: 'Saving your license details',
  vehicle: 'Saving your vehicle',
  documents: 'Uploading your documents',
};

/**
 * Runs the four-call rider application. If a step fails, calling run() again
 * resumes from the failed step instead of re-registering (which would fail
 * with "email already exists" and burn the 5/min auth rate limit).
 */
export class RiderApplicationSession {
  private token: string | null = null;
  private completed = new Set<ApplicationStep>();
  private uploaded = new Set<DocumentType>();

  get hasStarted(): boolean {
    return this.completed.size > 0;
  }

  async run(app: RiderApplication, onStep: (step: ApplicationStep) => void): Promise<void> {
    if (!this.completed.has('account')) {
      onStep('account');
      const auth = await request<AuthData>(endpoints.register, {
        method: 'POST',
        body: {
          firstName: app.firstName.trim(),
          lastName: app.lastName.trim() || undefined,
          email: app.email.trim(),
          password: app.password,
          phoneNumber: normalizePhone(app.phoneNumber),
          role: 'RIDER',
        },
      });
      if (!auth?.accessToken) throw new Error('Account created but no access token was returned.');
      this.token = auth.accessToken;
      this.completed.add('account');
    }

    const token = this.token;
    if (!token) throw new Error('Session lost. Please refresh the page and try again.');

    if (!this.completed.has('rider')) {
      onStep('rider');
      await request(endpoints.riderRegister, {
        method: 'POST',
        token,
        body: { licenseNumber: app.licenseNumber.trim() },
      });
      this.completed.add('rider');
    }

    if (!this.completed.has('vehicle')) {
      onStep('vehicle');
      await request(endpoints.riderVehicles, {
        method: 'POST',
        token,
        body: {
          plateNumber: app.vehicle.plateNumber.trim(),
          make: app.vehicle.make.trim(),
          model: app.vehicle.model.trim(),
          year: app.vehicle.year,
          color: app.vehicle.color.trim(),
        },
      });
      this.completed.add('vehicle');
    }

    if (!this.completed.has('documents')) {
      onStep('documents');
      const uploads: Array<[DocumentType, File | null]> = [
        [documentTypes.driverLicense, app.driverLicense],
        [documentTypes.nationalId, app.nationalId],
        [documentTypes.vehiclePermit, app.vehiclePermit],
      ];
      for (const [type, file] of uploads) {
        if (!file || this.uploaded.has(type)) continue;
        const form = new FormData();
        form.append('file', file);
        await request(endpoints.riderDocumentUpload, {
          method: 'POST',
          token,
          query: { type },
          body: form,
          timeoutMs: 90_000,
        });
        this.uploaded.add(type);
      }
      this.completed.add('documents');
    }
  }
}

/* ── Rider & Future Fleet Portal Types + API Helpers ─────────────────── */

export interface RiderProfile {
  id?: string;
  licenseNumber?: string;
  verificationStatus?: string;
  rejectionReason?: string | null;
  averageRating?: number;
  totalRides?: number;
  online?: boolean;
  isOnline?: boolean;
}

export interface Vehicle {
  id: string;
  plateNumber: string;
  make: string;
  model: string;
  year: number;
  color: string;
  photoUrl?: string | null;
  active?: boolean;
}

export interface RiderDocument {
  id?: string;
  documentId?: string;
  documentType?: string;
  type?: string;
  status?: string;
  fileUrl?: string;
  uploadedAt?: string;
  createdAt?: string;
}

export interface RideRecord {
  id: string;
  status?: string;
  pickupAddress?: string;
  dropoffAddress?: string;
  destinationAddress?: string;
  fare?: number;
  estimatedFare?: number;
  actualFare?: number;
  finalFare?: number;
  customerName?: string;
  distanceKm?: number;
  createdAt?: string;
  completedAt?: string;
}

export interface RiderDashboardStats {
  totalRides?: number;
  completedRides?: number;
  cancelledRides?: number;
  todayRides?: number;
  totalEarnings?: number;
  todayEarnings?: number;
  averageRating?: number;
  [key: string]: unknown;
}

export interface SpringPage<T> {
  content: T[];
  totalElements?: number;
  totalPages?: number;
  number?: number;
  size?: number;
}

export function fetchRiderProfile(token: string) {
  return request<RiderProfile>(endpoints.riderProfile, { token });
}

export function setRiderOnlineStatus(token: string, online: boolean) {
  return request<unknown>(online ? endpoints.riderOnline : endpoints.riderOffline, {
    method: 'POST',
    token,
  });
}

export function fetchRiderVehicles(token: string) {
  return request<Vehicle[]>(endpoints.riderVehicles, { token });
}

export function addRiderVehicle(token: string, vehicle: VehicleDetails) {
  return request<Vehicle>(endpoints.riderVehicles, {
    method: 'POST',
    token,
    body: vehicle,
  });
}

export function deleteRiderVehicle(token: string, id: string) {
  return request<void>(`${endpoints.riderVehicles}/${id}`, {
    method: 'DELETE',
    token,
  });
}

export function uploadVehiclePhoto(token: string, id: string, file: File) {
  const form = new FormData();
  form.append('file', file);
  return request<Vehicle>(`${endpoints.riderVehicles}/${id}/photo`, {
    method: 'POST',
    token,
    body: form,
    timeoutMs: 90_000,
  });
}

export function fetchRiderDocuments(token: string) {
  return request<RiderDocument[]>(endpoints.riderDocuments, { token });
}

export function uploadRiderDocument(token: string, type: DocumentType, file: File) {
  const form = new FormData();
  form.append('file', file);
  return request<RiderDocument>(endpoints.riderDocumentUpload, {
    method: 'POST',
    token,
    query: { type },
    body: form,
    timeoutMs: 90_000,
  });
}

export function fetchDashboardStats(token: string) {
  return request<RiderDashboardStats>(endpoints.ridesDashboardStats, { token });
}

export function fetchActiveRide(token: string) {
  return request<RideRecord | null>(endpoints.ridesActive, { token });
}

export async function fetchRideHistory(token: string, page = 0, size = 50): Promise<RideRecord[]> {
  const res = await request<SpringPage<RideRecord> | RideRecord[]>(endpoints.ridesHistory, {
    token,
    query: { page: String(page), size: String(size) },
  });
  if (Array.isArray(res)) return res;
  return Array.isArray(res?.content) ? res.content : [];
}

export function exportRidesToCsv(rides: RideRecord[], filename = 'saferide-rider-trips.csv') {
  const headers = ['Trip ID', 'Date', 'Status', 'Pickup', 'Dropoff', 'Customer', 'Fare (K)'];
  const rows = rides.map((r) => [
    r.id,
    r.createdAt ? new Date(r.createdAt).toLocaleString() : '',
    r.status ?? '',
    r.pickupAddress ?? '',
    r.dropoffAddress ?? r.destinationAddress ?? '',
    r.customerName ?? '',
    String(r.finalFare ?? r.actualFare ?? r.fare ?? r.estimatedFare ?? 0),
  ]);
  const csv = [headers, ...rows]
    .map((row) => row.map((cell) => `"${String(cell).replace(/"/g, '""')}"`).join(','))
    .join('\r\n');

  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  a.click();
  URL.revokeObjectURL(url);
}

export function registerRiderProfile(token: string, licenseNumber: string) {
  return request<RiderProfile>(endpoints.riderRegister, {
    method: 'POST',
    token,
    body: { licenseNumber: licenseNumber.trim() },
  });
}
