package com.saferide.backend.admin.service;

import com.saferide.backend.admin.dto.AdminRiderDetailResponse;
import com.saferide.backend.admin.dto.AdminRiderSummaryResponse;
import com.saferide.backend.admin.dto.AdminStatisticsResponse;
import com.saferide.backend.document.repository.DocumentRepository;
import com.saferide.backend.notification.service.NotificationService;
import com.saferide.backend.rider.model.RiderProfile;
import com.saferide.backend.rider.repository.RiderProfileRepository;
import com.saferide.backend.rider.service.RiderService;
import com.saferide.backend.user.model.User;
import com.saferide.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminService {

    private final RiderService riderService;
    private final RiderProfileRepository riderProfileRepository;
    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    // ─── Verification ──────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<AdminRiderSummaryResponse> getPendingRiders(Pageable pageable) {
        return riderProfileRepository
                .findByVerificationStatus(RiderProfile.VerificationStatus.PENDING, pageable)
                .map(this::toSummary);
    }

    /**
     * GET /admin/riders — list ALL riders, optionally filtered by verification status.
     */
    @Transactional(readOnly = true)
    public Page<AdminRiderSummaryResponse> getAllRiders(
            RiderProfile.VerificationStatus status, Pageable pageable) {

        if (status != null) {
            return riderProfileRepository
                    .findByVerificationStatus(status, pageable)
                    .map(this::toSummary);
        }
        return riderProfileRepository.findAll(pageable).map(this::toSummary);
    }

    /**
     * GET /admin/riders/{id} — full details including uploaded documents.
     */
    @Transactional(readOnly = true)
    public AdminRiderDetailResponse getRiderDetail(UUID riderId) {
        RiderProfile profile = riderProfileRepository.findById(riderId)
                .orElseThrow(() -> new com.saferide.backend.shared.exception
                        .ResourceNotFoundException("RiderProfile", riderId.toString()));

        List<AdminRiderDetailResponse.DocumentSummary> docs = documentRepository
                .findByUserId(profile.getUser().getId())
                .stream()
                .map(doc -> AdminRiderDetailResponse.DocumentSummary.builder()
                        .documentId(doc.getId())
                        .documentType(doc.getDocumentType().name())
                        .fileUrl(doc.getFilePath())
                        .status(doc.getStatus().name())
                        .build())
                .toList();

        return AdminRiderDetailResponse.builder()
                .riderId(profile.getId())
                .fullName(profile.getUser().getFirstName() + " " + profile.getUser().getLastName())
                .email(profile.getUser().getEmail())
                .phoneNumber(profile.getUser().getPhoneNumber())
                .licenseNumber(profile.getLicenseNumber())
                .verificationStatus(profile.getVerificationStatus())
                .rejectionReason(profile.getRejectionReason())
                .documents(docs)
                .build();
    }

    @Transactional
    public void approveRider(UUID riderId, UUID adminId) {
        RiderProfile profile = riderService.updateVerificationStatus(
                riderId, RiderProfile.VerificationStatus.APPROVED, null, adminId);

        notificationService.sendEmail(
                profile.getUser().getEmail(),
                "SafeRide: Your rider profile has been approved",
                NotificationTemplates.approvalEmail(profile.getUser().getFirstName())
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
                NotificationTemplates.rejectionEmail(profile.getUser().getFirstName(), reason)
        );
        log.info("Rider {} rejected by admin {}: {}", riderId, adminId, reason);
    }

    @Transactional
    public void suspendRider(UUID riderId, String reason, UUID adminId) {
        RiderProfile profile = riderService.updateVerificationStatus(
                riderId, RiderProfile.VerificationStatus.SUSPENDED, reason, adminId);

        // Force offline immediately
        profile.setOnline(false);
        riderProfileRepository.save(profile);

        notificationService.sendEmail(
                profile.getUser().getEmail(),
                "SafeRide: Your account has been suspended",
                NotificationTemplates.suspensionEmail(profile.getUser().getFirstName(), reason)
        );
        log.info("Rider {} suspended by admin {}: {}", riderId, adminId, reason);
    }

    @Transactional
    public void activateRider(UUID riderId, UUID adminId) {
        RiderProfile profile = riderService.updateVerificationStatus(
                riderId, RiderProfile.VerificationStatus.APPROVED, null, adminId);

        notificationService.sendEmail(
                profile.getUser().getEmail(),
                "SafeRide: Your account has been reactivated",
                NotificationTemplates.activationEmail(profile.getUser().getFirstName())
        );
        log.info("Rider {} reactivated by admin {}", riderId, adminId);
    }

    // ─── Statistics ────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public AdminStatisticsResponse getStatistics() {
        long totalRiders    = userRepository.countByRole(User.Role.RIDER);
        long totalCustomers = userRepository.countByRole(User.Role.CUSTOMER);
        long pendingRiders  = riderProfileRepository
                .countByVerificationStatus(RiderProfile.VerificationStatus.PENDING);
        long approvedRiders = riderProfileRepository
                .countByVerificationStatus(RiderProfile.VerificationStatus.APPROVED);
        long onlineRiders   = riderProfileRepository.countByOnlineTrue();

        return AdminStatisticsResponse.builder()
                .totalRiders(totalRiders)
                .totalCustomers(totalCustomers)
                .pendingVerification(pendingRiders)
                .approvedRiders(approvedRiders)
                .onlineRiders(onlineRiders)
                .build();
    }

    // ─── Helpers ───────────────────────────────────────────────────────────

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