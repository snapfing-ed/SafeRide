package com.saferide.backend.user.controller;

import com.saferide.backend.shared.dto.ApiResponse;
import com.saferide.backend.user.dto.ChangePasswordRequest;
import com.saferide.backend.user.dto.UpdateFcmTokenRequest;
import com.saferide.backend.user.dto.UpdateUserRequest;
import com.saferide.backend.user.dto.UserProfileResponse;
import com.saferide.backend.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * User self-service endpoints (any authenticated role).
 * All routes are under /api/v1/users/**.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /**
     * GET /api/v1/users/profile
     * Returns the authenticated user's own profile.
     */
    @GetMapping("/profile")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getProfile(
            @AuthenticationPrincipal UserDetails principal
    ) {
        UUID userId = userService.findEntityByEmail(principal.getUsername()).getId();
        return ResponseEntity.ok(ApiResponse.success(
                userService.getProfile(userId), "Profile retrieved."));
    }

    /**
     * PUT /api/v1/users/profile
     * Update first/last name, email, phone.
     */
    @PutMapping("/profile")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateProfile(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody UpdateUserRequest request
    ) {
        UUID userId = userService.findEntityByEmail(principal.getUsername()).getId();
        return ResponseEntity.ok(ApiResponse.success(
                userService.updateProfile(userId, request), "Profile updated."));
    }

    /**
     * POST /api/v1/users/profile/photo
     * Accepts multipart/form-data with a "file" part. Works for any
     * authenticated role (customer or rider) -- see UserService
     * uploadProfilePhoto() javadoc.
     */
    @PostMapping(value = "/profile/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<UserProfileResponse>> uploadProfilePhoto(
            @AuthenticationPrincipal UserDetails principal,
            @RequestPart("file") MultipartFile file
    ) {
        UUID userId = userService.findEntityByEmail(principal.getUsername()).getId();
        return ResponseEntity.ok(ApiResponse.success(
                userService.uploadProfilePhoto(userId, file), "Profile photo updated."));
    }

    /**
     * POST /api/v1/users/change-password
     */
    @PostMapping("/change-password")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        UUID userId = userService.findEntityByEmail(principal.getUsername()).getId();
        userService.changePassword(userId, request);
        return ResponseEntity.ok(ApiResponse.success(null, "Password changed successfully."));
    }

    /**
     * PUT /api/v1/users/me/fcm-token
     * Registers/overwrites the caller's device FCM token for push
     * notifications. Called on login and whenever Firebase issues a
     * fresh token on the client.
     */
    @PutMapping("/me/fcm-token")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> updateFcmToken(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody UpdateFcmTokenRequest request
    ) {
        UUID userId = userService.findEntityByEmail(principal.getUsername()).getId();
        userService.updateFcmToken(userId, request.getFcmToken());
        return ResponseEntity.ok(ApiResponse.success(null, "FCM token updated"));
    }

    /**
     * GET /api/v1/users/{id}
     * Admins can look up any user; regular users can only see themselves.
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or #id == authentication.principal.username")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getUserById(
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                userService.getProfile(id), "User retrieved."));
    }
}
