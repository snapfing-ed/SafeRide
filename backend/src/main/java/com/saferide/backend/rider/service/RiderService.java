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
import com.saferide.backend.document.dto.DocumentUploadResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RiderService {

    private final RiderProfileRepository riderProfileRepository;
    private final DocumentRepository documentRepository;
    private final FileStorageService fileStorageService;
    private final UserService userService;

    // â”€â”€â”€ Profile Registration â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    /**
     * Create a rider profile for an existing RIDER-role user.
     * Called once after initial registration; subsequent calls are rejected.
     */
    @Transactional
    public RiderProfileResponse registerProfile(UUID userId, RiderRegistrationRequest request) {
        User user = userService.findById(userId);

        if (user.getRole() != User.Role.RIDER) {
            throw new IllegalArgumentException("Only users with the RIDER role can register a rider profile.");
        }
        java.util.Optional<RiderProfile> existingProfile = riderProfileRepository.findByUserId(userId);
        if (existingProfile.isPresent()) {
            RiderProfile existing = existingProfile.get();
            RiderProfile.VerificationStatus current = existing.getVerificationStatus();
            if (current == RiderProfile.VerificationStatus.BASIC_PENDING) {
                throw new IllegalArgumentException("Your account is waiting for admin approval. You can submit your licence details once you are approved for onboarding.");
            }
            if (current != RiderProfile.VerificationStatus.ONBOARDING) {
                throw new IllegalArgumentException("A rider profile already exists for this account.");
            }
            if (riderProfileRepository.existsByLicenseNumber(request.getLicenseNumber())) {
                throw new IllegalArgumentException("This license number is already registered.");
            }
            existing.setLicenseNumber(request.getLicenseNumber());
            existing.setVerificationStatus(RiderProfile.VerificationStatus.PENDING);
            RiderProfile submitted = riderProfileRepository.save(existing);
            log.info("Rider {} submitted onboarding details (license: {})", userId, request.getLicenseNumber());
            return RiderProfileResponse.from(submitted);
        }
        if (riderProfileRepository.existsByLicenseNumber(request.getLicenseNumber())) {
            throw new IllegalArgumentException("This license number is already registered.");
        }

        RiderProfile profile = RiderProfile.builder()
                .user(user)
                .licenseNumber(request.getLicenseNumber())
                .verificationStatus(RiderProfile.VerificationStatus.PENDING)
                .build();

        profile = riderProfileRepository.save(profile);
        log.info("Rider profile created for user {} (license: {})", userId, request.getLicenseNumber());
        return RiderProfileResponse.from(profile);
    }

    // â”€â”€â”€ Profile Reads â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    @Transactional(readOnly = true)
    public RiderProfileResponse getProfile(UUID userId) {
        RiderProfile profile = findByUserId(userId);
        return RiderProfileResponse.from(profile);
    }

    @Transactional(readOnly = true)
    public RiderProfileResponse getProfileById(UUID profileId) {
        RiderProfile profile = riderProfileRepository.findById(profileId)
                .orElseThrow(() -> new ResourceNotFoundException("RiderProfile", profileId.toString()));
        return RiderProfileResponse.from(profile);
    }

    @Transactional(readOnly = true)
    public Page<RiderProfile> findPendingRiders(Pageable pageable) {
        return riderProfileRepository.findByVerificationStatus(
                RiderProfile.VerificationStatus.PENDING, pageable);
    }

    @Transactional
    public RiderProfile updateVerificationStatus(
            UUID riderId,
            RiderProfile.VerificationStatus newStatus,
            String rejectionReason,
            UUID reviewerId) {

        RiderProfile profile = riderProfileRepository.findById(riderId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "RiderProfile", riderId.toString()));

        profile.setVerificationStatus(newStatus);
        profile.setRejectionReason(
                newStatus == RiderProfile.VerificationStatus.REJECTED ? rejectionReason : null);
        profile.setReviewedAt(java.time.Instant.now());

        if (reviewerId != null) {
            User reviewer = userService.findById(reviewerId);
            profile.setReviewedBy(reviewer);
        }

        return riderProfileRepository.save(profile);
    }

    // â”€â”€â”€ Online / Offline Toggle â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    /**
     * A rider can only go online if their profile is APPROVED.
     */
    @Transactional
    public RiderProfileResponse setOnlineStatus(UUID userId, boolean online) {
        RiderProfile profile = findByUserId(userId);

        if (online && profile.getVerificationStatus() != RiderProfile.VerificationStatus.APPROVED) {
            throw new RiderNotVerifiedException(
                    "Your profile must be approved before you can go online. " +
                            "Current status: " + profile.getVerificationStatus()
            );
        }

        profile.setOnline(online);
        profile = riderProfileRepository.save(profile);
        log.info("Rider {} is now {}", userId, online ? "ONLINE" : "OFFLINE");
        return RiderProfileResponse.from(profile);
    }

    // â”€â”€â”€ Document Upload â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    /**
     * Upload a verification document (license photo, permit, etc.).
     * Re-uploading the same document type replaces the previous file.
     */
    @Transactional
    public DocumentUploadResponse uploadDocument(UUID userId,
                                                 Document.DocumentType documentType,
                                                 MultipartFile file) {
        User user = userService.findById(userId);

        // Delete any previous file of this type for this user
        List<Document> existing = documentRepository.findByUserIdAndDocumentType(userId, documentType);
        for (Document old : existing) {
            fileStorageService.delete(old.getFilePath());
            documentRepository.delete(old);
        }

        String subfolder = switch (documentType) {
            case DRIVER_LICENSE  -> "licenses";
            case VEHICLE_PERMIT  -> "permits";
            case NATIONAL_ID     -> "ids";
            case PROFILE_PHOTO   -> "photos";
        };

        String storedPath = fileStorageService.store(file, subfolder);

        Document document = Document.builder()
                .user(user)
                .documentType(documentType)
                .filePath(storedPath)
                .originalFileName(file.getOriginalFilename())
                .status(Document.DocumentStatus.PENDING)
                .build();

        document = documentRepository.save(document);

        // Mirror the URL back onto the rider profile for quick access
        updateProfileDocumentUrl(userId, documentType, storedPath);

        log.info("User {} uploaded {} document ({})", userId, documentType, storedPath);
        return DocumentUploadResponse.from(document);
    }

    @Transactional(readOnly = true)
    public List<DocumentUploadResponse> getDocuments(UUID userId) {
        return documentRepository.findByUserId(userId)
                .stream()
                .map(DocumentUploadResponse::from)
                .toList();
    }

    // â”€â”€â”€ Internal Helpers â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    @Transactional(readOnly = true)
    public RiderProfile findByUserId(UUID userId) {
        return riderProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("RiderProfile", userId.toString()));
    }

    private void updateProfileDocumentUrl(UUID userId, Document.DocumentType type, String url) {
        riderProfileRepository.findByUserId(userId).ifPresent(profile -> {
            switch (type) {
                case DRIVER_LICENSE -> profile.setLicenseDocumentUrl(url);
                case VEHICLE_PERMIT -> profile.setPermitDocumentUrl(url);
                default -> { /* other types don't map to rider profile fields */ }
            }
            riderProfileRepository.save(profile);
        });
    }
}

// NOTE: added at the end of the class body (before closing brace)
// This resolves the emailâ†’UUID lookup used by the controller layer.