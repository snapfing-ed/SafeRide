export type VerificationStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'SUSPENDED ';

export interface AdminRiderSummary {
    riderId: string;
    fullName: string;
    email: string;
    phoneNumber: string;
    verificationStatus: VerificationStatus;
    submittedAt: string; // ISO 8601 date string
}

export interface DocumentSummary {
    documentId: string;
    documentType: string;
    fileUrl: string;
    status: string;
}

export interface AdminRiderDetail {
    riderId: string;
    fullName: string;
    email: string;
    phoneNumber: string;
    licenseNumber: string;
    verificationStatus: VerificationStatus;
    rejectionReason?: string | null;
    documents: DocumentSummary[];
}

export interface Page<T> {
    content: T[];
    totalElements: number;
    totalPages: number;
    number: number;
    size: number;
}