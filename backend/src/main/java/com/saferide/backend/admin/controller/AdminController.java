package com.saferide.backend.admin.controller;

import com.saferide.backend.admin.dto.AdminRiderSummaryResponse;
import com.saferide.backend.admin.dto.RejectRiderRequest;
import com.saferide.backend.admin.service.AdminService;
import com.saferide.backend.shared.dto.ApiResponse;
import com.saferide.backend.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Admin verification endpoints.
 * All routes are under /api/v1/admin/riders/** and require ROLE_ADMIN.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/admin/riders")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;
    private final UserService userService;   // used to resolve email → UUID, same as RiderController

    /**
     * GET /api/v1/admin/riders/pending
     */
    @GetMapping("/pending")
    public ResponseEntity<ApiResponse<Page<AdminRiderSummaryResponse>>> getPendingRiders(
            Pageable pageable
    ) {
        Page<AdminRiderSummaryResponse> result = adminService.getPendingRiders(pageable);
        return ResponseEntity.ok(ApiResponse.success(result, "Pending riders retrieved."));
    }

    /**
     * POST /api/v1/admin/riders/{id}/approve
     */
    @PostMapping("/{id}/approve")
    public ResponseEntity<ApiResponse<Void>> approveRider(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable UUID id
    ) {
        UUID adminId = resolveUserId(principal);
        adminService.approveRider(id, adminId);
        return ResponseEntity.ok(ApiResponse.success(null, "Rider approved."));
    }

    /**
     * POST /api/v1/admin/riders/{id}/reject
     */
    @PostMapping("/{id}/reject")
    public ResponseEntity<ApiResponse<Void>> rejectRider(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable UUID id,
            @Valid @RequestBody RejectRiderRequest request
    ) {
        UUID adminId = resolveUserId(principal);
        adminService.rejectRider(id, request.getReason(), adminId);
        return ResponseEntity.ok(ApiResponse.success(null, "Rider rejected."));
    }

    // ─── Helper ───────────────────────────────────────────────────────────

    /**
     * The JWT subject (UserDetails.username) is the admin's email.
     * Resolve to UUID the same way RiderController does — never trust an ID in the request.
     */
    private UUID resolveUserId(UserDetails principal) {
        return userService.findEntityByEmail(principal.getUsername()).getId();
    }
}
