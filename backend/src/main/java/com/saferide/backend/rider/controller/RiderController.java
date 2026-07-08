package com.saferide.backend.rider.controller;

import com.saferide.backend.document.dto.DocumentUploadResponse;
import com.saferide.backend.document.model.Document;
import com.saferide.backend.rider.dto.RiderProfileResponse;
import com.saferide.backend.rider.dto.RiderRegistrationRequest;
import com.saferide.backend.rider.service.RiderService;
import com.saferide.backend.shared.dto.ApiResponse;
import com.saferide.backend.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

/**
 * Rider self-service endpoints.
 * All routes are under /api/v1/rider/** and require ROLE_RIDER (or ROLE_ADMIN).
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/rider")
@RequiredArgsConstructor
public class RiderController {

    private final RiderService riderService;
    private final UserService userService;   // used to resolve email → UUID

    // ─── Profile Registration ──────────────────────────────────────────────

    /**
     * POST /api/v1/rider/register
     *
     * Called once after account creation to submit license number.
     * Profile status starts as PENDING until an admin approves.
     */
    @PostMapping("/register")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<ApiResponse<RiderProfileResponse>> register(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody RiderRegistrationRequest request
    ) {
        UUID userId = resolveUserId(principal);
        RiderProfileResponse response = riderService.registerProfile(userId, request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response,
                        "Rider profile created. Please upload your documents for verification."));
    }

    // ─── Profile Read ──────────────────────────────────────────────────────

    /**
     * GET /api/v1/rider/profile
     */
    @GetMapping("/profile")
    @PreAuthorize("hasAnyRole('RIDER', 'ADMIN')")
    public ResponseEntity<ApiResponse<RiderProfileResponse>> getProfile(
            @AuthenticationPrincipal UserDetails principal
    ) {
        UUID userId = resolveUserId(principal);
        return ResponseEntity.ok(ApiResponse.success(
                riderService.getProfile(userId), "Profile retrieved."));
    }

    // ─── Online / Offline ──────────────────────────────────────────────────

    /**
     * POST /api/v1/rider/online  – go available for ride requests.
     * Requires APPROVED verification status.
     */
    @PostMapping("/online")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<ApiResponse<RiderProfileResponse>> goOnline(
            @AuthenticationPrincipal UserDetails principal
    ) {
        UUID userId = resolveUserId(principal);
        return ResponseEntity.ok(ApiResponse.success(
                riderService.setOnlineStatus(userId, true), "You are now online."));
    }

    /**
     * POST /api/v1/rider/offline
     */
    @PostMapping("/offline")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<ApiResponse<RiderProfileResponse>> goOffline(
            @AuthenticationPrincipal UserDetails principal
    ) {
        UUID userId = resolveUserId(principal);
        return ResponseEntity.ok(ApiResponse.success(
                riderService.setOnlineStatus(userId, false), "You are now offline."));
    }

    // ─── Document Upload ───────────────────────────────────────────────────

    /**
     * POST /api/v1/rider/documents/upload?type=DRIVER_LICENSE
     *
     * Accepts multipart/form-data with a "file" part.
     * Valid types: DRIVER_LICENSE, VEHICLE_PERMIT, NATIONAL_ID, PROFILE_PHOTO
     *
     * curl example:
     *   curl -X POST ".../documents/upload?type=DRIVER_LICENSE" \
     *        -H "Authorization: Bearer <token>" \
     *        -F "file=@/path/to/license.jpg"
     */
    @PostMapping(value = "/documents/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<ApiResponse<DocumentUploadResponse>> uploadDocument(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam("type") Document.DocumentType documentType,
            @RequestPart("file") MultipartFile file
    ) {
        UUID userId = resolveUserId(principal);
        DocumentUploadResponse response = riderService.uploadDocument(userId, documentType, file);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Document uploaded. Pending admin review."));
    }

    /**
     * GET /api/v1/rider/documents
     *
     * List all documents uploaded by the authenticated rider.
     */
    @GetMapping("/documents")
    @PreAuthorize("hasAnyRole('RIDER', 'ADMIN')")
    public ResponseEntity<ApiResponse<List<DocumentUploadResponse>>> getDocuments(
            @AuthenticationPrincipal UserDetails principal
    ) {
        UUID userId = resolveUserId(principal);
        return ResponseEntity.ok(ApiResponse.success(
                riderService.getDocuments(userId), "Documents retrieved."));
    }

    // ─── Helper ───────────────────────────────────────────────────────────

    /**
     * The JWT subject (stored as UserDetails.username) is the user's email.
     * We resolve the UUID via UserService to avoid trusting any ID in the request body.
     */
    private UUID resolveUserId(UserDetails principal) {
        return userService.findEntityByEmail(principal.getUsername()).getId();
    }
}