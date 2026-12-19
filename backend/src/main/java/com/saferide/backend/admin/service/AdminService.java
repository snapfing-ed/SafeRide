package com.saferide.backend.admin.service;

import com.saferide.backend.admin.dto.AdminRiderDetailResponse;
import com.saferide.backend.admin.dto.AdminRiderSummaryResponse;
import com.saferide.backend.admin.dto.AdminStatisticsResponse;
import com.saferide.backend.admin.dto.RegistrationTrendPoint;
import com.saferide.backend.admin.dto.RiderHotspot;
import com.saferide.backend.admin.dto.RiderStatusCount;
import com.saferide.backend.admin.dto.RideTrendPoint;
import com.saferide.backend.document.repository.DocumentRepository;
import com.saferide.backend.notification.service.NotificationService;
import com.saferide.backend.rider.model.RiderProfile;
import com.saferide.backend.rider.repository.RiderProfileRepository;
import com.saferide.backend.ride.repository.RideRepository;
import com.saferide.backend.rider.service.RiderService;
import com.saferide.backend.user.model.User;
import com.saferide.backend.user.repository.UserRepository;
import com.saferide.backend.vehicle.model.Vehicle;
import com.saferide.backend.vehicle.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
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
    private final VehicleRepository vehicleRepository;
    private final RideRepository rideRepository;

    // â”€â”€â”€ Verification â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    @Transactional(readOnly = true)
    public Page<AdminRiderSummaryResponse> getPendingRiders(Pageable pageable) {
        return riderProfileRepository
                .findByVerificationStatusIn(java.util.List.of(RiderProfile.VerificationStatus.BASIC_PENDING, RiderProfile.VerificationStatus.PENDING), pageable)
                .map(this::toSummary);
    }

    /**
     * GET /admin/riders â€” list ALL riders, optionally filtered by verification status.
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
     * GET /admin/riders/{id} â€” full details including uploaded documents and
     * current vehicle (if any).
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

        // A rider may have zero, one, or multiple vehicles on file. Surface
        // the first active one as "current" â€” same simplification the ride
        // side already makes (Ride.vehicleId is a single plain UUID, not a
        // list). Falls back to any vehicle if none are marked active, since
        // an inactive-but-only vehicle is still more useful to show than
        // nothing at all.
        Vehicle vehicle = vehicleRepository.findByRiderProfileId(profile.getId())
                .stream()
                .filter(Vehicle::isActive)
                .findFirst()
                .or(() -> vehicleRepository.findByRiderProfileId(profile.getId()).stream().findFirst())
                .orElse(null);

        AdminRiderDetailResponse.AdminRiderDetailResponseBuilder builder = AdminRiderDetailResponse.builder()
                .riderId(profile.getId())
                .fullName(profile.getUser().getFirstName() + " " + profile.getUser().getLastName())
                .email(profile.getUser().getEmail())
                .phoneNumber(profile.getUser().getPhoneNumber())
                .licenseNumber(profile.getLicenseNumber())
                .verificationStatus(profile.getVerificationStatus())
                .rejectionReason(profile.getRejectionReason())
                .documents(docs);

        if (vehicle != null) {
            builder.vehicleMake(vehicle.getMake())
                    .vehicleModel(vehicle.getModel())
                    .vehicleYear(vehicle.getYear())
                    .vehicleColor(vehicle.getColor())
                    .vehiclePlateNumber(vehicle.getPlateNumber())
                    .vehiclePhotoUrl(vehicle.getPhotoUrl());
        }

        return builder.build();
    }

    @Transactional
    public void approveRider(UUID riderId, UUID adminId) {
        RiderProfile before = riderProfileRepository.findById(riderId)
                .orElseThrow(() -> new com.saferide.backend.shared.exception.ResourceNotFoundException(
                        "RiderProfile", riderId.toString()));
        RiderProfile.VerificationStatus from = before.getVerificationStatus();
        if (from != RiderProfile.VerificationStatus.BASIC_PENDING
                && from != RiderProfile.VerificationStatus.PENDING) {
            throw new IllegalArgumentException("Only riders awaiting review can be approved.");
        }
        boolean preApproval = from == RiderProfile.VerificationStatus.BASIC_PENDING;
        RiderProfile profile = riderService.updateVerificationStatus(
                riderId,
                preApproval ? RiderProfile.VerificationStatus.ONBOARDING : RiderProfile.VerificationStatus.APPROVED,
                null, adminId);

        if (preApproval) {
            notificationService.sendEmail(
                    profile.getUser().getEmail(),
                    "SafeRide: Complete your rider application",
                    "Hi " + profile.getUser().getFirstName() + ", your account has been pre-approved. "
                            + "Sign in to SafeRide and submit your licence, vehicle and documents to finish your application."
            );
            log.info("Rider {} pre-approved for onboarding by admin {}", riderId, adminId);
            return;
        }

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

    // â”€â”€â”€ Statistics â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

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


    /**
     * Resolve a RiderProfile ID (used throughout the admin UI, e.g. drawer
     * URLs) to the underlying User ID that rides.rider_id actually
     * references. Needed because RideService.getHistory() matches against
     * r.rider.id (User), not RiderProfile.id -- passing the profile ID
     * straight through silently returns zero rides for every rider.
     */
    @Transactional(readOnly = true)
    public UUID resolveUserIdForRiderProfile(UUID riderProfileId) {
        RiderProfile profile = riderProfileRepository.findById(riderProfileId)
                .orElseThrow(() -> new com.saferide.backend.shared.exception
                        .ResourceNotFoundException("RiderProfile", riderProfileId.toString()));
        return profile.getUser().getId();
    }


    // â”€â”€â”€ Analytics â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    @Transactional(readOnly = true)
    public List<RideTrendPoint> getRideTrends(int days) {
        List<Object[]> rows = rideRepository.findDailyRideTrends(days);
        List<RideTrendPoint> result = new ArrayList<>();
        for (Object[] row : rows) {
            result.add(RideTrendPoint.builder()
                    .day(((java.sql.Date) row[0]).toLocalDate())
                    .rideCount(((Number) row[1]).longValue())
                    .revenue(new BigDecimal(row[2].toString()))
                    .build());
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<RegistrationTrendPoint> getRegistrationTrends(int weeks) {
        List<Object[]> rows = userRepository.findWeeklyRegistrationTrends(weeks);
        java.util.Map<String, RegistrationTrendPoint> byWeek = new java.util.LinkedHashMap<>();
        DateTimeFormatter labelFormat = DateTimeFormatter.ofPattern("MMM d");

        for (Object[] row : rows) {
            LocalDate weekStart = ((java.sql.Timestamp) row[0]).toLocalDateTime().toLocalDate();
            String role = row[1].toString();
            long count = ((Number) row[2]).longValue();
            String label = weekStart.format(labelFormat);

            RegistrationTrendPoint point = byWeek.computeIfAbsent(label, l ->
                    RegistrationTrendPoint.builder().weekLabel(l).riderCount(0).customerCount(0).build());

            if ("RIDER".equals(role)) {
                point.setRiderCount(point.getRiderCount() + count);
            } else if ("CUSTOMER".equals(role)) {
                point.setCustomerCount(point.getCustomerCount() + count);
            }
            // ADMIN registrations intentionally excluded â€” not meaningful
            // for a "platform growth" chart.
        }
        return new ArrayList<>(byWeek.values());
    }

    @Transactional(readOnly = true)
    public List<RiderStatusCount> getRiderStatusCounts() {
        List<RiderStatusCount> result = new ArrayList<>();
        for (RiderProfile.VerificationStatus status : RiderProfile.VerificationStatus.values()) {
            long count = riderProfileRepository.countByVerificationStatus(status);
            result.add(RiderStatusCount.builder().status(status.name()).count(count).build());
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<RiderHotspot> getRiderHotspots() {
        List<Object[]> rows = riderProfileRepository.findRiderPositionsForHeatmap();
        List<RiderHotspot> result = new ArrayList<>();
        for (Object[] row : rows) {
            UUID riderId = (UUID) row[0];
            String firstName = (String) row[1];
            String lastName = (String) row[2];
            BigDecimal lat = (BigDecimal) row[3];
            BigDecimal lng = (BigDecimal) row[4];
            boolean online = (boolean) row[5];

            result.add(RiderHotspot.builder()
                    .riderId(riderId)
                    .fullName(firstName + " " + lastName)
                    .latitude(lat)
                    .longitude(lng)
                    .online(online)
                    .build());
        }
        return result;
    }

    // â”€â”€â”€ Helpers â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    private AdminRiderSummaryResponse toSummary(RiderProfile profile) {
        return AdminRiderSummaryResponse.builder()
                .riderId(profile.getId())
                .fullName(profile.getUser().getFirstName() + " " + profile.getUser().getLastName())
                .email(profile.getUser().getEmail())
                .licenseNumber(profile.getLicenseNumber())
                .verificationStatus(profile.getVerificationStatus())
                .submittedAt(profile.getCreatedAt())
                .averageRating(profile.getAverageRating())
                .totalRides(profile.getTotalRides())
                .build();
    }
}
