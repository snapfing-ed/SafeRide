package com.saferide.backend.rider.service;

import com.saferide.backend.document.model.Document;
import com.saferide.backend.document.repository.DocumentRepository;
import com.saferide.backend.document.service.FileStorageService;
import com.saferide.backend.rider.dto.RiderProfileResponse;
import com.saferide.backend.rider.dto.RiderRegistrationRequest;
import com.saferide.backend.rider.exception.RiderNotVerifiedException;
import com.saferide.backend.rider.model.RiderProfile;
import com.saferide.backend.rider.repository.RiderProfileRepository;
import com.saferide.backend.shared.exception.ResourceNotFoundException;
import com.saferide.backend.user.model.User;
import com.saferide.backend.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("RiderService Unit Tests")
class RiderServiceTest {

    @Mock RiderProfileRepository riderProfileRepository;
    @Mock DocumentRepository documentRepository;
    @Mock FileStorageService fileStorageService;
    @Mock UserService userService;

    @InjectMocks RiderService riderService;

    private User testRider;
    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        testRider = User.builder()
                .email("rider@test.com")
                .firstName("Test")
                .lastName("Rider")
                .role(User.Role.RIDER)
                .active(true)
                .suspended(false)
                .build();
        // Inject the UUID via reflection (same pattern as AuthServiceTest)
        setId(testRider, userId);
    }

    // ─── Registration ──────────────────────────────────────────────────────

    @Nested
    @DisplayName("registerProfile()")
    class RegisterProfile {

        @Test
        @DisplayName("Success: creates PENDING profile")
        void success() {
            RiderRegistrationRequest req = new RiderRegistrationRequest();
            req.setLicenseNumber("ZM-LIC-0001");

            when(userService.findById(userId)).thenReturn(testRider);
            when(riderProfileRepository.existsByUserId(userId)).thenReturn(false);
            when(riderProfileRepository.existsByLicenseNumber("ZM-LIC-0001")).thenReturn(false);
            when(riderProfileRepository.save(any())).thenAnswer(inv -> {
                RiderProfile saved = inv.getArgument(0);
                setId(saved, UUID.randomUUID());
                return saved;
            });

            RiderProfileResponse response = riderService.registerProfile(userId, req);

            assertThat(response).isNotNull();
            assertThat(response.getVerificationStatus())
                    .isEqualTo(RiderProfile.VerificationStatus.PENDING);
            assertThat(response.getLicenseNumber()).isEqualTo("ZM-LIC-0001");
            verify(riderProfileRepository).save(any(RiderProfile.class));
        }

        @Test
        @DisplayName("Fail: non-rider user is rejected")
        void nonRiderRejected() {
            testRider.setRole(User.Role.CUSTOMER);
            when(userService.findById(userId)).thenReturn(testRider);

            assertThatThrownBy(() -> riderService.registerProfile(userId, new RiderRegistrationRequest()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("RIDER role");
        }

        @Test
        @DisplayName("Fail: duplicate profile is rejected")
        void duplicateProfile() {
            when(userService.findById(userId)).thenReturn(testRider);
            when(riderProfileRepository.existsByUserId(userId)).thenReturn(true);

            assertThatThrownBy(() -> riderService.registerProfile(userId, new RiderRegistrationRequest()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("already exists");
        }

        @Test
        @DisplayName("Fail: duplicate license number is rejected")
        void duplicateLicense() {
            RiderRegistrationRequest req = new RiderRegistrationRequest();
            req.setLicenseNumber("TAKEN-001");

            when(userService.findById(userId)).thenReturn(testRider);
            when(riderProfileRepository.existsByUserId(userId)).thenReturn(false);
            when(riderProfileRepository.existsByLicenseNumber("TAKEN-001")).thenReturn(true);

            assertThatThrownBy(() -> riderService.registerProfile(userId, req))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("license number");
        }
    }

    // ─── Online Status ─────────────────────────────────────────────────────

    @Nested
    @DisplayName("setOnlineStatus()")
    class OnlineStatus {

        private RiderProfile approvedProfile;

        @BeforeEach
        void setUp() {
            approvedProfile = RiderProfile.builder()
                    .user(testRider)
                    .licenseNumber("ZM-LIC-0001")
                    .verificationStatus(RiderProfile.VerificationStatus.APPROVED)
                    .build();
            setId(approvedProfile, UUID.randomUUID());
        }

        @Test
        @DisplayName("Approved rider can go online")
        void goOnline_approved() {
            when(riderProfileRepository.findByUserId(userId)).thenReturn(Optional.of(approvedProfile));
            when(riderProfileRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            RiderProfileResponse response = riderService.setOnlineStatus(userId, true);

            assertThat(response.isOnline()).isTrue();
        }

        @Test
        @DisplayName("PENDING rider cannot go online")
        void goOnline_pending_throws() {
            approvedProfile.setVerificationStatus(RiderProfile.VerificationStatus.PENDING);
            when(riderProfileRepository.findByUserId(userId)).thenReturn(Optional.of(approvedProfile));

            assertThatThrownBy(() -> riderService.setOnlineStatus(userId, true))
                    .isInstanceOf(RiderNotVerifiedException.class)
                    .hasMessageContaining("PENDING");
        }

        @Test
        @DisplayName("Any rider can go offline regardless of status")
        void goOffline_alwaysAllowed() {
            approvedProfile.setOnline(true);
            when(riderProfileRepository.findByUserId(userId)).thenReturn(Optional.of(approvedProfile));
            when(riderProfileRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            RiderProfileResponse response = riderService.setOnlineStatus(userId, false);

            assertThat(response.isOnline()).isFalse();
        }
    }

    // ─── Document Upload ───────────────────────────────────────────────────

    @Nested
    @DisplayName("uploadDocument()")
    class UploadDocument {

        @Test
        @DisplayName("Success: stores file and creates Document record")
        void success() {
            MockMultipartFile file = new MockMultipartFile(
                    "file", "license.jpg", "image/jpeg", "fake-image-bytes".getBytes()
            );

            when(userService.findById(userId)).thenReturn(testRider);
            when(documentRepository.findByUserIdAndDocumentType(userId, Document.DocumentType.DRIVER_LICENSE))
                    .thenReturn(List.of());
            when(fileStorageService.store(file, "licenses")).thenReturn("licenses/abc123.jpg");
            when(documentRepository.save(any())).thenAnswer(inv -> {
                Document saved = inv.getArgument(0);
                setId(saved, UUID.randomUUID());
                return saved;
            });
            when(riderProfileRepository.findByUserId(userId)).thenReturn(Optional.empty());

            var response = riderService.uploadDocument(userId, Document.DocumentType.DRIVER_LICENSE, file);

            assertThat(response).isNotNull();
            assertThat(response.getDocumentType()).isEqualTo("DRIVER_LICENSE");
            assertThat(response.getStatus()).isEqualTo("PENDING");
            verify(fileStorageService).store(file, "licenses");
            verify(documentRepository).save(any(Document.class));
        }

        @Test
        @DisplayName("Re-upload: deletes old file before storing new one")
        void reUpload_deletesOldFile() {
            Document existing = Document.builder()
                    .user(testRider)
                    .documentType(Document.DocumentType.DRIVER_LICENSE)
                    .filePath("licenses/old.jpg")
                    .build();
            setId(existing, UUID.randomUUID());

            MockMultipartFile newFile = new MockMultipartFile(
                    "file", "new_license.jpg", "image/jpeg", "new-bytes".getBytes()
            );

            when(userService.findById(userId)).thenReturn(testRider);
            when(documentRepository.findByUserIdAndDocumentType(userId, Document.DocumentType.DRIVER_LICENSE))
                    .thenReturn(List.of(existing));
            when(fileStorageService.store(newFile, "licenses")).thenReturn("licenses/new123.jpg");
            when(documentRepository.save(any())).thenAnswer(inv -> {
                Document saved = inv.getArgument(0);
                setId(saved, UUID.randomUUID());
                return saved;
            });
            when(riderProfileRepository.findByUserId(userId)).thenReturn(Optional.empty());

            riderService.uploadDocument(userId, Document.DocumentType.DRIVER_LICENSE, newFile);

            verify(fileStorageService).delete("licenses/old.jpg");
            verify(documentRepository).delete(existing);
        }
    }

    // ─── Utility ──────────────────────────────────────────────────────────

    @SuppressWarnings("all")
    private static void setId(Object entity, UUID id) {
        try {
            // Walk up the class hierarchy to find the "id" field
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