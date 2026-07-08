package com.saferide.backend.admin.service;

import com.saferide.backend.admin.dto.AdminRiderSummaryResponse;
import com.saferide.backend.notification.service.NotificationService;
import com.saferide.backend.rider.model.RiderProfile;
import com.saferide.backend.rider.service.RiderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminService {

    private final RiderService riderService;
    private final NotificationService notificationService;

    @Transactional(readOnly = true)
    public Page<AdminRiderSummaryResponse> getPendingRiders(Pageable pageable) {
        Page<RiderProfile> pending = riderService.findPendingRiders(pageable);
        return pending.map(this::toSummary);
    }

    @Transactional
    public void approveRider(UUID riderId, UUID adminId) {
        RiderProfile profile = riderService.updateVerificationStatus(
                riderId, RiderProfile.VerificationStatus.APPROVED, null, adminId);

        notificationService.sendEmail(
                profile.getUser().getEmail(),
                "SafeRide: Your rider profile has been approved",
                "Congratulations! You can now go online and accept rides."
        );
        log.info("Rider {} approved by admin {}", riderId, adminId);
    }

    @Transactional
    public void rejectRider(UUID riderId, String reason, UUID adminId) {
        RiderProfile profile = riderService.updateVerificationStatus(
                riderId, RiderProfile.VerificationStatus.REJECTED, reason, adminId);

        notificationService.sendEmail(
                profile.getUser().getEmail(),
                "SafeRide: Your rider application was not approved",
                "Reason: " + reason
        );
        log.info("Rider {} rejected by admin {}: {}", riderId, adminId, reason);
    }

    private AdminRiderSummaryResponse toSummary(RiderProfile profile) {
        return AdminRiderSummaryResponse.builder()
                .riderId(profile.getId())
                .fullName(profile.getUser().getFirstName() + " " + profile.getUser().getLastName())
                .email(profile.getUser().getEmail())
                .licenseNumber(profile.getLicenseNumber())
                .verificationStatus(profile.getVerificationStatus())
                .submittedAt(profile.getCreatedAt())
                .build();
    }
}
