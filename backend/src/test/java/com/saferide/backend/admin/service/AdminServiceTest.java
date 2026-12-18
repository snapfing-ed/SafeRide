package com.saferide.backend.admin.service;

import com.saferide.backend.admin.dto.AdminRiderDetailResponse;
import com.saferide.backend.admin.dto.AdminRiderSummaryResponse;
import com.saferide.backend.admin.dto.AdminStatisticsResponse;
import com.saferide.backend.document.model.Document;
import com.saferide.backend.document.repository.DocumentRepository;
import com.saferide.backend.notification.service.NotificationService;
import com.saferide.backend.rider.model.RiderProfile;
import com.saferide.backend.rider.repository.RiderProfileRepository;
import com.saferide.backend.rider.service.RiderService;
import com.saferide.backend.shared.exception.ResourceNotFoundException;
import com.saferide.backend.user.model.User;
import com.saferide.backend.user.repository.UserRepository;
import com.saferide.backend.ride.repository.RideRepository;
import com.saferide.backend.vehicle.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AdminService Unit Tests")
class AdminServiceTest {

    @Mock RiderService riderService;
    @Mock RiderProfileRepository riderProfileRepository;
    @Mock DocumentRepository documentRepository;
    @Mock UserRepository userRepository;
    @Mock NotificationService notificationService;

    @Mock VehicleRepository vehicleRepository;
    @Mock RideRepository rideRepository;

    @InjectMocks AdminService adminService;

    private User riderUser;
    private RiderProfile riderProfile;
    private UUID riderId;
    private UUID adminId;

    @BeforeEach
    void setUp() {
        riderId = UUID.randomUUID();
        adminId = UUID.randomUUID();

        riderUser = User.builder()
                .email("chanda@test.com")
                .firstName("Chanda")
                .lastName("Mwale")
                .role(User.Role.RIDER)
                .build();

        riderProfile = RiderProfile.builder()
                .user(riderUser)
                .licenseNumber("ZM-LIC-0001")
                .verificationStatus(RiderProfile.VerificationStatus.PENDING)
                .build();

        setId(riderProfile, riderId);
    }

    // ─── Pending Riders ────────────────────────────────────────────────────

    @Nested
    @DisplayName("getPendingRiders()")
    class GetPendingRiders {

        @Test
        @DisplayName("Returns mapped summary page")
        void returnsMappedPage() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<RiderProfile> profilePage = new PageImpl<>(List.of(riderProfile), pageable, 1);
            when(riderProfileRepository.findByVerificationStatus(
                    RiderProfile.VerificationStatus.PENDING, pageable)).thenReturn(profilePage);

            Page<AdminRiderSummaryResponse> result = adminService.getPendingRiders(pageable);

            assertThat(result.getTotalElements()).isEqualTo(1);
            assertThat(result.getContent().get(0).getEmail()).isEqualTo("chanda@test.com");
        }

        @Test
        @DisplayName("Returns empty page when none pending")
        void returnsEmptyPage() {
            Pageable pageable = PageRequest.of(0, 10);
            when(riderProfileRepository.findByVerificationStatus(
                    RiderProfile.VerificationStatus.PENDING, pageable))
                    .thenReturn(new PageImpl<>(List.of(), pageable, 0));

            Page<AdminRiderSummaryResponse> result = adminService.getPendingRiders(pageable);

            assertThat(result.getTotalElements()).isZero();
        }
    }

    // ─── All Riders ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getAllRiders()")
    class GetAllRiders {

        @Test
        @DisplayName("No filter: returns all riders")
        void noFilter_returnsAll() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<RiderProfile> all = new PageImpl<>(List.of(riderProfile), pageable, 1);
            when(riderProfileRepository.findAll(pageable)).thenReturn(all);

            Page<AdminRiderSummaryResponse> result = adminService.getAllRiders(null, pageable);

            assertThat(result.getTotalElements()).isEqualTo(1);
            verify(riderProfileRepository).findAll(pageable);
            verify(riderProfileRepository, never()).findByVerificationStatus(any(), any(Pageable.class));
        }

        @Test
        @DisplayName("With status filter: delegates to findByVerificationStatus")
        void withFilter_filtersCorrectly() {
            Pageable pageable = PageRequest.of(0, 10);
            riderProfile.setVerificationStatus(RiderProfile.VerificationStatus.APPROVED);
            Page<RiderProfile> filtered = new PageImpl<>(List.of(riderProfile), pageable, 1);
            when(riderProfileRepository.findByVerificationStatus(
                    RiderProfile.VerificationStatus.APPROVED, pageable)).thenReturn(filtered);

            Page<AdminRiderSummaryResponse> result = adminService.getAllRiders(
                    RiderProfile.VerificationStatus.APPROVED, pageable);

            assertThat(result.getContent().get(0).getVerificationStatus())
                    .isEqualTo(RiderProfile.VerificationStatus.APPROVED);
        }
    }

    // ─── Rider Detail ──────────────────────────────────────────────────────

    @Nested
    @DisplayName("getRiderDetail()")
    class GetRiderDetail {

        @Test
        @DisplayName("Returns full detail with documents")
        void returnsDetailWithDocs() {
            Document doc = Document.builder()
                    .user(riderUser)
                    .documentType(Document.DocumentType.DRIVER_LICENSE)
                    .filePath("licenses/abc.jpg")
                    .status(Document.DocumentStatus.PENDING)
                    .build();
            setId(doc, UUID.randomUUID());

            when(riderProfileRepository.findById(riderId)).thenReturn(Optional.of(riderProfile));
            when(documentRepository.findByUserId(riderUser.getId())).thenReturn(List.of(doc));
            when(vehicleRepository.findByRiderProfileId(any())).thenReturn(List.of());

            AdminRiderDetailResponse detail = adminService.getRiderDetail(riderId);

            assertThat(detail.getRiderId()).isEqualTo(riderId);
            assertThat(detail.getDocuments()).hasSize(1);
            assertThat(detail.getDocuments().get(0).getDocumentType()).isEqualTo("DRIVER_LICENSE");
        }

        @Test
        @DisplayName("Throws when rider not found")
        void throwsWhenNotFound() {
            when(riderProfileRepository.findById(riderId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> adminService.getRiderDetail(riderId))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    // ─── Approve ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("approveRider()")
    class ApproveRider {

        @Test
        @DisplayName("Updates status and sends approval email")
        void approvesAndNotifies() {
            riderProfile.setVerificationStatus(RiderProfile.VerificationStatus.APPROVED);
            when(riderService.updateVerificationStatus(
                    riderId, RiderProfile.VerificationStatus.APPROVED, null, adminId))
                    .thenReturn(riderProfile);

            adminService.approveRider(riderId, adminId);

            verify(notificationService).sendEmail(
                    eq("chanda@test.com"),
                    contains("approved"),
                    contains("Chanda"));
        }
    }

    // ─── Reject ───────────────────────────────────────────────────────────

    @Nested
    @DisplayName("rejectRider()")
    class RejectRider {

        @Test
        @DisplayName("Updates status with reason and sends rejection email")
        void rejectsWithReasonAndNotifies() {
            String reason = "Blurry license photo";
            riderProfile.setVerificationStatus(RiderProfile.VerificationStatus.REJECTED);
            riderProfile.setRejectionReason(reason);

            when(riderService.updateVerificationStatus(
                    riderId, RiderProfile.VerificationStatus.REJECTED, reason, adminId))
                    .thenReturn(riderProfile);

            adminService.rejectRider(riderId, reason, adminId);

            verify(notificationService).sendEmail(
                    eq("chanda@test.com"),
                    contains("approved"),  // subject contains "not approved"
                    contains(reason));
        }
    }

    // ─── Suspend ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("suspendRider()")
    class SuspendRider {

        @Test
        @DisplayName("Suspends rider, forces offline, sends email")
        void suspendsAndForcesOffline() {
            String reason = "Multiple safety complaints";
            riderProfile.setOnline(true);
            riderProfile.setVerificationStatus(RiderProfile.VerificationStatus.SUSPENDED);

            when(riderService.updateVerificationStatus(
                    riderId, RiderProfile.VerificationStatus.SUSPENDED, reason, adminId))
                    .thenReturn(riderProfile);
            when(riderProfileRepository.save(any())).thenReturn(riderProfile);

            adminService.suspendRider(riderId, reason, adminId);

            assertThat(riderProfile.isOnline()).isFalse();
            verify(riderProfileRepository).save(riderProfile);
            verify(notificationService).sendEmail(
                    eq("chanda@test.com"),
                    contains("suspended"),
                    contains(reason));
        }
    }

    // ─── Statistics ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getStatistics()")
    class GetStatistics {

        @Test
        @DisplayName("Returns correct counts from repositories")
        void returnsCorrectCounts() {
            when(userRepository.countByRole(User.Role.RIDER)).thenReturn(50L);
            when(userRepository.countByRole(User.Role.CUSTOMER)).thenReturn(200L);
            when(riderProfileRepository.countByVerificationStatus(
                    RiderProfile.VerificationStatus.PENDING)).thenReturn(5L);
            when(riderProfileRepository.countByVerificationStatus(
                    RiderProfile.VerificationStatus.APPROVED)).thenReturn(40L);
            when(riderProfileRepository.countByOnlineTrue()).thenReturn(12L);

            AdminStatisticsResponse stats = adminService.getStatistics();

            assertThat(stats.getTotalRiders()).isEqualTo(50L);
            assertThat(stats.getTotalCustomers()).isEqualTo(200L);
            assertThat(stats.getPendingVerification()).isEqualTo(5L);
            assertThat(stats.getApprovedRiders()).isEqualTo(40L);
            assertThat(stats.getOnlineRiders()).isEqualTo(12L);
        }
    }

    // ─── Utility ──────────────────────────────────────────────────────────

    @SuppressWarnings("all")
    private static void setId(Object entity, UUID id) {
        try {
            Class<?> clazz = entity.getClass();
            while (clazz != null) {
                try {
                    var field = clazz.getDeclaredField("id");
                    field.setAccessible(true);
                    field.set(entity, id);
                    return;
                } catch (NoSuchFieldException e) {
                    clazz = clazz.getSuperclass();
                }
            }
            throw new RuntimeException("No 'id' field found on " + entity.getClass());
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }
}