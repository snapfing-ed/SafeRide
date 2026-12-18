package com.saferide.backend.admin.dto;

import com.saferide.backend.rider.model.RiderProfile;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class AdminRiderSummaryResponse {

    private UUID riderId;
    private String fullName;
    private String email;
    private String licenseNumber;
    private RiderProfile.VerificationStatus verificationStatus;
    private Instant submittedAt;
    private BigDecimal averageRating;
    private int totalRides;

    // TODO: swap for a static mapper (e.g. AdminRiderSummaryResponse.from(profile))
    // once you confirm exact RiderProfile field names — placeholder call sites below
    // assume getUser().getFirstName()/getLastName()/getEmail() and getLicenseNumber().
}