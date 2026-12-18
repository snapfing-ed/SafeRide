package com.saferide.backend.admin.controller;

import com.saferide.backend.admin.dto.AdminRiderDetailResponse;
import com.saferide.backend.admin.dto.AdminRiderSummaryResponse;
import com.saferide.backend.admin.dto.AdminStatisticsResponse;
import com.saferide.backend.admin.dto.RegistrationTrendPoint;
import com.saferide.backend.admin.dto.RiderHotspot;
import com.saferide.backend.admin.dto.RiderStatusCount;
import com.saferide.backend.admin.dto.RideTrendPoint;
import com.saferide.backend.admin.dto.RejectRiderRequest;
import com.saferide.backend.admin.dto.SuspendRiderRequest;
import com.saferide.backend.admin.service.AdminService;
import com.saferide.backend.ride.dto.RideResponse;
import com.saferide.backend.ride.service.RideService;
import com.saferide.backend.rider.model.RiderProfile;
import com.saferide.backend.shared.dto.ApiResponse;
import com.saferide.backend.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Admin management endpoints.
 * All routes under /api/v1/admin/** — ROLE_ADMIN only.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;
    private final UserService userService;
    private final RideService rideService;

    // ─── Rider Listing ─────────────────────────────────────────────────────

    /**
     * GET /api/v1/admin/riders/pending
     * Shortcut for dispatchers who only want the verification queue.
     */
    @GetMapping("/riders/pending")
    public ResponseEntity<ApiResponse<Page<AdminRiderSummaryResponse>>> getPendingRiders(
            Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                adminService.getPendingRiders(pageable), "Pending riders retrieved."));
    }

    /**
     * GET /api/v1/admin/riders?status=APPROVED&page=0&size=20
     * List ALL riders. Optional ?status= filter accepts any VerificationStatus value.
     */
    @GetMapping("/riders")
    public ResponseEntity<ApiResponse<Page<AdminRiderSummaryResponse>>> getAllRiders(
            @RequestParam(required = false) RiderProfile.VerificationStatus status,
            Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                adminService.getAllRiders(status, pageable), "Riders retrieved."));
    }

    /**
     * GET /api/v1/admin/riders/{id}
     * Full rider detail including all uploaded documents.
     */
    @GetMapping("/riders/{id}")
    public ResponseEntity<ApiResponse<AdminRiderDetailResponse>> getRiderDetail(
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                adminService.getRiderDetail(id), "Rider detail retrieved."));
    }

    /**
     * GET /api/v1/admin/riders/{id}/rides
     * Ride history for a specific rider, for admin review (e.g. investigating
     * complaints, verifying activity before suspension). Reuses
     * RideService.getHistory() directly with the target rider's ID rather than
     * the admin's own ID.
     */
    @GetMapping("/riders/{id}/rides")
    public ResponseEntity<ApiResponse<Page<RideResponse>>> getRiderRideHistory(
            @PathVariable UUID id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            Pageable pageable
    ) {
        UUID riderUserId = adminService.resolveUserIdForRiderProfile(id);
        Page<RideResponse> response = rideService.getHistory(riderUserId, from, to, pageable);
        return ResponseEntity.ok(ApiResponse.success(response, "Rider ride history retrieved."));
    }

    // ─── Verification Actions ──────────────────────────────────────────────

    /**
     * POST /api/v1/admin/riders/{id}/approve
     */
    @PostMapping("/riders/{id}/approve")
    public ResponseEntity<ApiResponse<Void>> approveRider(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable UUID id
    ) {
        adminService.approveRider(id, resolveAdminId(principal));
        return ResponseEntity.ok(ApiResponse.success(null, "Rider approved successfully."));
    }

    /**
     * POST /api/v1/admin/riders/{id}/reject
     * Body: { "reason": "Blurry license photo" }
     */
    @PostMapping("/riders/{id}/reject")
    public ResponseEntity<ApiResponse<Void>> rejectRider(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable UUID id,
            @Valid @RequestBody RejectRiderRequest request
    ) {
        adminService.rejectRider(id, request.getReason(), resolveAdminId(principal));
        return ResponseEntity.ok(ApiResponse.success(null, "Rider rejected."));
    }

    // ─── Account Management ────────────────────────────────────────────────

    /**
     * POST /api/v1/admin/riders/{id}/suspend
     * Body: { "reason": "Multiple complaints received" }
     */
    @PostMapping("/riders/{id}/suspend")
    public ResponseEntity<ApiResponse<Void>> suspendRider(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable UUID id,
            @Valid @RequestBody SuspendRiderRequest request
    ) {
        adminService.suspendRider(id, request.getReason(), resolveAdminId(principal));
        return ResponseEntity.ok(ApiResponse.success(null, "Rider suspended."));
    }

    /**
     * POST /api/v1/admin/riders/{id}/activate
     * Re-approves a previously suspended rider.
     */
    @PostMapping("/riders/{id}/activate")
    public ResponseEntity<ApiResponse<Void>> activateRider(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable UUID id
    ) {
        adminService.activateRider(id, resolveAdminId(principal));
        return ResponseEntity.ok(ApiResponse.success(null, "Rider reactivated."));
    }

    // ─── Ride Monitoring ────────────────────────────────────────────────────

    /**
     * GET /api/v1/admin/rides/active
     * All active rides platform-wide (not scoped to any single user), for
     * the Ride Monitoring dashboard.
     */
    @GetMapping("/rides/active")
    public ResponseEntity<ApiResponse<List<RideResponse>>> getAllActiveRides() {
        return ResponseEntity.ok(ApiResponse.success(
                rideService.getAllActiveRides(), "Active rides retrieved."));
    }

    /**
     * GET /api/v1/admin/rides?status=&from=&to=&page=&size=
     * All rides platform-wide, for Trip Report exports. Unscoped -- unlike
     * /admin/riders/{id}/rides, not tied to a single rider.
     */
    @GetMapping("/rides")
    public ResponseEntity<ApiResponse<Page<RideResponse>>> getAllRidesForAdmin(
            @RequestParam(required = false) com.saferide.backend.ride.model.Ride.RideStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                rideService.getAllRidesForAdmin(status, from, to, pageable), "Rides retrieved."));
    }

    // ─── Statistics ────────────────────────────────────────────────────────

    /**
     * GET /api/v1/admin/statistics
     */
    @GetMapping("/statistics")
    public ResponseEntity<ApiResponse<AdminStatisticsResponse>> getStatistics() {
        return ResponseEntity.ok(ApiResponse.success(
                adminService.getStatistics(), "Statistics retrieved."));
    }


    // ─── Analytics ─────────────────────────────────────────────────────────

    /**
     * GET /api/v1/admin/analytics/rides?days=7
     * Daily ride count + revenue for RideTrendsChart / RevenueTrendsChart.
     */
    @GetMapping("/analytics/rides")
    public ResponseEntity<ApiResponse<List<RideTrendPoint>>> getRideTrends(
            @RequestParam(defaultValue = "7") int days
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                adminService.getRideTrends(days), "Ride trends retrieved."));
    }

    /**
     * GET /api/v1/admin/analytics/registrations?weeks=4
     * Weekly rider/customer signups for RegistrationTrendsChart.
     */
    @GetMapping("/analytics/registrations")
    public ResponseEntity<ApiResponse<List<RegistrationTrendPoint>>> getRegistrationTrends(
            @RequestParam(defaultValue = "4") int weeks
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                adminService.getRegistrationTrends(weeks), "Registration trends retrieved."));
    }

    /**
     * GET /api/v1/admin/analytics/rider-status
     * Verification status breakdown for RiderStatusChart.
     */
    @GetMapping("/analytics/rider-status")
    public ResponseEntity<ApiResponse<List<RiderStatusCount>>> getRiderStatusCounts() {
        return ResponseEntity.ok(ApiResponse.success(
                adminService.getRiderStatusCounts(), "Rider status counts retrieved."));
    }

    /**
     * GET /api/v1/admin/analytics/hotspots
     * Real rider positions (last known lat/lng) for RiderHotspotHeatmap.
     */
    @GetMapping("/analytics/hotspots")
    public ResponseEntity<ApiResponse<List<RiderHotspot>>> getRiderHotspots() {
        return ResponseEntity.ok(ApiResponse.success(
                adminService.getRiderHotspots(), "Rider hotspots retrieved."));
    }

    // ─── Helper ───────────────────────────────────────────────────────────

    private UUID resolveAdminId(UserDetails principal) {
        return userService.findEntityByEmail(principal.getUsername()).getId();
    }
}
