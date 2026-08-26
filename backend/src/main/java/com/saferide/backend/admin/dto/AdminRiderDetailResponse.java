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

    // Vehicle fields — null if the rider has no vehicle on file yet.
    // A rider can technically have multiple Vehicle rows (VehicleRepository
    // supports it), but the admin detail view only needs to show their
    // current/active one, same simplification RideResponse.from(ride, vehicle)
    // already makes for ride-level vehicle display.
    private String vehicleMake;
    private String vehicleModel;
    private int vehicleYear;
    private String vehicleColor;
    private String vehiclePlateNumber;
    private String vehiclePhotoUrl;

    @Data
    @Builder
    public static class DocumentSummary {
        private UUID documentId;
        private String documentType;
        private String fileUrl;
        private String status;
    }
}
