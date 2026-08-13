package com.saferide.backend.ride.controller;

import com.saferide.backend.rating.dto.RateRideRequest;
import com.saferide.backend.rating.dto.RatingResponse;
import com.saferide.backend.rating.service.RatingService;
import com.saferide.backend.ride.dto.CancelRideRequest;
import com.saferide.backend.ride.dto.CreateRideRequest;
import com.saferide.backend.ride.dto.FareEstimateResponse;
import com.saferide.backend.ride.dto.RideResponse;
import com.saferide.backend.ride.dto.RiderDashboardStatsResponse;
import com.saferide.backend.ride.service.RideService;
import com.saferide.backend.shared.dto.ApiResponse;
import com.saferide.backend.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/rides")
@RequiredArgsConstructor
public class RideController {

    private final RideService rideService;
    private final RatingService ratingService;
    private final UserService userService;

    @GetMapping("/estimate-fare")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<FareEstimateResponse>> estimateFare(
            @RequestParam BigDecimal pickupLatitude,
            @RequestParam BigDecimal pickupLongitude,
            @RequestParam BigDecimal dropoffLatitude,
            @RequestParam BigDecimal dropoffLongitude
    ) {
        FareEstimateResponse response = rideService.estimateFare(
                pickupLatitude, pickupLongitude, dropoffLatitude, dropoffLongitude);
        return ResponseEntity.ok(ApiResponse.success(response, "Fare estimated."));
    }

    @PostMapping("/request")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<RideResponse>> requestRide(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody CreateRideRequest request
    ) {
        UUID customerId = resolveUserId(principal);
        RideResponse response = rideService.requestRide(customerId, request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Ride requested. Looking for nearby riders."));
    }

    @PostMapping("/{id}/accept")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<ApiResponse<RideResponse>> acceptRide(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable UUID id
    ) {
        UUID riderId = resolveUserId(principal);
        return ResponseEntity.ok(ApiResponse.success(
                rideService.acceptRide(id, riderId), "Ride accepted."));
    }

    @PostMapping("/{id}/start")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<ApiResponse<RideResponse>> startRide(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable UUID id
    ) {
        UUID riderId = resolveUserId(principal);
        return ResponseEntity.ok(ApiResponse.success(
                rideService.startRide(id, riderId), "Ride started."));
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<ApiResponse<RideResponse>> completeRide(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable UUID id
    ) {
        UUID riderId = resolveUserId(principal);
        return ResponseEntity.ok(ApiResponse.success(
                rideService.completeRide(id, riderId), "Ride completed."));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<RideResponse>> cancelRide(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable UUID id,
            @Valid @RequestBody CancelRideRequest request
    ) {
        UUID userId = resolveUserId(principal);
        RideResponse response = rideService.cancelRide(id, userId, isAdmin(principal), request);
        return ResponseEntity.ok(ApiResponse.success(response, "Ride cancelled."));
    }

    @PostMapping("/{id}/rate")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<RatingResponse>> rateRide(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable UUID id,
            @Valid @RequestBody RateRideRequest request
    ) {
        UUID customerId = resolveUserId(principal);
        RatingResponse response = ratingService.rateRide(id, customerId, request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Rating submitted."));
    }

    /**
     * GET /api/v1/rides/dashboard-stats -- rider-only, backs the "Today's
     * Earnings" and "Total Rides" tiles on RiderDashboard. Both figures are
     * computed live per request; see RideService.getRiderDashboardStats().
     */
    @GetMapping("/dashboard-stats")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<ApiResponse<RiderDashboardStatsResponse>> getDashboardStats(
            @AuthenticationPrincipal UserDetails principal
    ) {
        UUID riderId = resolveUserId(principal);
        RiderDashboardStatsResponse response = rideService.getRiderDashboardStats(riderId);
        return ResponseEntity.ok(ApiResponse.success(response, "Dashboard stats retrieved."));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<RideResponse>> getRide(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable UUID id
    ) {
        UUID userId = resolveUserId(principal);
        RideResponse response = rideService.getRide(id, userId, isAdmin(principal));
        return ResponseEntity.ok(ApiResponse.success(response, "Ride retrieved."));
    }

    @GetMapping("/active")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<RideResponse>>> getActiveRides(
            @AuthenticationPrincipal UserDetails principal
    ) {
        UUID userId = resolveUserId(principal);
        return ResponseEntity.ok(ApiResponse.success(
                rideService.getActiveRides(userId), "Active rides retrieved."));
    }

    @GetMapping("/history")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Page<RideResponse>>> getHistory(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            Pageable pageable
    ) {
        UUID userId = resolveUserId(principal);
        Page<RideResponse> response = rideService.getHistory(userId, from, to, pageable);
        return ResponseEntity.ok(ApiResponse.success(response, "Ride history retrieved."));
    }

    // ─── Helpers ────────────────────────────────────────────────────────────

    private UUID resolveUserId(UserDetails principal) {
        return userService.findEntityByEmail(principal.getUsername()).getId();
    }

    private boolean isAdmin(UserDetails principal) {
        return principal.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
}
