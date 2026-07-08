package com.saferide.backend.admin.service;

import com.saferide.backend.admin.dto.AdminRiderSummaryResponse;
import com.saferide.backend.notification.service.NotificationService;
import com.saferide.backend.rider.model.RiderProfile;
import com.saferide.backend.rider.service.RiderService;
import com.saferide.backend.shared.exception.ResourceNotFoundException;
import com.saferide.backend.user.model.User;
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

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private RiderService riderService;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private AdminService adminService;

    private User buildUser(UUID id, String email) {
        return User.builder()
                .id(id)
                .email(email)
                .firstName("Test")
                .lastName("Rider")
                .role(User.Role.RIDER)
                .build();
    }

    private RiderProfile buildProfile(UUID riderId, User user, RiderProfile.VerificationStatus status) {
        return RiderProfile.builder()
                .id(riderId)
                .user(user)
                .licenseNumber("LIC-2026-001")
                .verificationStatus(status)
                .build();
    }

    @Nested
    class GetPendingRiders {

        @Test
        void returnsMappedSummaryPage() {
            UUID userId = UUID.randomUUID();
            UUID riderId = UUID.randomUUID();
            User user = buildUser(userId, "chanda@test.com");
            RiderProfile profile = buildProfile(riderId, user, RiderProfile.VerificationStatus.PENDING);

            Pageable pageable = PageRequest.of(0, 10);
            Page<RiderProfile> profilePage = new PageImpl<>(List.of(profile), pageable, 1);

            when(riderService.findPendingRiders(pageable)).thenReturn(profilePage);

            Page<AdminRiderSummaryResponse> result = adminService.getPendingRiders(pageable);

            assertThat(result.getTotalElements()).isEqualTo(1);
            AdminRiderSummaryResponse summary = result.getContent().get(0);
            assertThat(summary.getRiderId()).isEqualTo(riderId);
            assertThat(summary.getEmail()).isEqualTo("chanda@test.com");
            assertThat(summary.getVerificationStatus()).isEqualTo(RiderProfile.VerificationStatus.PENDING);
        }

        @Test
        void returnsEmptyPageWhenNoneAreP ending() {
            Pageable pageable = PageRequest.of(0, 10);
            when(riderService.findPendingRiders(pageable))
                    .thenReturn(new PageImpl<>(List.of(), pageable, 0));

            Page<AdminRiderSummaryResponse> result = adminService.getPendingRiders(pageable);

            assertThat(result.getTotalElements()).isZero();
        }
    }

    @Nested
    class ApproveRider {

        @Test
        void updatesStatusAndSendsNotification() {
            UUID riderId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            User user = buildUser(UUID.randomUUID(), "chanda@test.com");
            RiderProfile approvedProfile =
                    buildProfile(riderId, user, RiderProfile.VerificationStatus.APPROVED);

            when(riderService.updateVerificationStatus(
                    eq(riderId), eq(RiderProfile.VerificationStatus.APPROVED), eq(null), eq(adminId)))
                    .thenReturn(approvedProfile);

            adminService.approveRider(riderId, adminId);

            verify(riderService).updateVerificationStatus(
                    riderId, RiderProfile.VerificationStatus.APPROVED, null, adminId);
            verify(notificationService).sendEmail(
                    eq("chanda@test.com"), anyString(), anyString());
        }

        @Test
        void propagatesNotFoundWhenRiderMissing() {
            UUID riderId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();

            when(riderService.updateVerificationStatus(
                    eq(riderId), any(), any(), eq(adminId)))
                    .thenThrow(new ResourceNotFoundException("RiderProfile", riderId.toString()));

            assertThrows(ResourceNotFoundException.class,
                    () -> adminService.approveRider(riderId, adminId));

            verifyNoInteractions(notificationService);
        }
    }

    @Nested
    class RejectRider {

        @Test
        void updatesStatusWithReasonAndSendsNotification() {
            UUID riderId = UUID.randomUUID();
            UUID adminId = UUID.randomUUID();
            String reason = "Blurry license photo";
            User user = buildUser(UUID.randomUUID(), "chanda@test.com");
            RiderProfile rejectedProfile =
                    buildProfile(riderId, user, RiderProfile.VerificationStatus.REJECTED);
            rejectedProfile.setRejectionReason(reason);

            when(riderService.updateVerificationStatus(
                    eq(riderId), eq(RiderProfile.VerificationStatus.REJECTED), eq(reason), eq(adminId)))
                    .thenReturn(rejectedProfile);

            adminService.rejectRider(riderId, reason, adminId);

            verify(riderService).updateVerificationStatus(
                    riderId, RiderProfile.VerificationStatus.REJECTED, reason, adminId);
            verify(notificationService).sendEmail(
                    eq("chanda@test.com"), anyString(), contains(reason));
        }
    }
}
