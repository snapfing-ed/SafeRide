package com.saferide.backend.rider.dto;

import com.saferide.backend.rider.model.RiderProfile;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class RiderProfileResponse {

    private UUID id;
    private UUID userId;
    private String email;
    private String fullName;
    private String licenseNumber;
    private RiderProfile.VerificationStatus verificationStatus;
    private String rejectionReason;
    private boolean online;
    private BigDecimal averageRating;
    private int totalRides;
    private Instant createdAt;

    public static RiderProfileResponse from(RiderProfile rp) {
        return RiderProfileResponse.builder()
                .id(rp.getId())
                .userId(rp.getUser().getId())
                .email(rp.getUser().getEmail())
                .fullName(rp.getUser().getFirstName() + " " + rp.getUser().getLastName())
                .licenseNumber(rp.getLicenseNumber())
                .verificationStatus(rp.getVerificationStatus())
                .rejectionReason(rp.getRejectionReason())
                .online(rp.isOnline())
                .averageRating(rp.getAverageRating())
                .totalRides(rp.getTotalRides())
                .createdAt(rp.getCreatedAt())
                .build();
    }
}
