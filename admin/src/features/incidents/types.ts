export type IncidentType =
  | 'RECKLESS_RIDING'
  | 'ABDUCTION_OF_CUSTOMER'
  | 'ABDUCTION_OF_RIDER'
  | 'ASSAULT'
  | 'THEFT'
  | 'ROUTE_DEVIATION'
  | 'HARASSMENT'
  | 'ACCIDENT'
  | 'IMPERSONATION'
  | 'OTHER';

export type IncidentSeverity = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
export type IncidentStatus = 'OPEN' | 'UNDER_INVESTIGATION' | 'RESOLVED' | 'CLOSED';

export interface IncidentReport {
  id: string;
  rideId: string | null;
  reportedByUserId: string;
  reportedByName: string;
  reportedAgainstUserId: string | null;
  reportedAgainstName: string | null;
  incidentType: IncidentType;
  severity: IncidentSeverity;
  description: string;
  incidentLatitude: number | null;
  incidentLongitude: number | null;
  incidentAddress: string | null;
  evidenceUrl: string | null;
  status: IncidentStatus;
  assignedToUserId: string | null;
  assignedToName: string | null;
  resolutionNotes: string | null;
  resolvedAt: string | null;
  authorityNotified: boolean;
  authorityNotifiedAt: string | null;
  createdAt: string;
}

export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}
