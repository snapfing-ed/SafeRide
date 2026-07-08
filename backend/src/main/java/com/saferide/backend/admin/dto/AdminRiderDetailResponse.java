package com.saferide.backend.admin.dto;

import com.saferide.backend.rider.model.RiderProfile;
import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
@Builder
public class AdminRiderDetailResponse {

    private UUID riderId;
    private String fullName;
    private String email;
    private String phoneNumber;
    private String licenseNumber;
    private RiderProfile.VerificationStatus verificationStatus;
    private String rejectionReason;       // null unless status == REJECTED
    private List<DocumentSummary> documents;

    @Data
    @Builder
    public static class DocumentSummary {
        private UUID documentId;
        private String documentType;
        private String fileUrl;
        private String status;
    }
}