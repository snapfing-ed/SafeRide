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