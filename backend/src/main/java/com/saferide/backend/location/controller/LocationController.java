package com.saferide.backend.location.controller;

import com.saferide.backend.location.dto.LocationResponse;
import com.saferide.backend.location.dto.LocationUpdateRequest;
import com.saferide.backend.location.dto.NearbyRiderResponse;
import com.saferide.backend.location.service.LocationService;
import com.saferide.backend.shared.dto.ApiResponse;
import com.saferide.backend.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Location & geospatial endpoints. Grouped under /api/v1/location/** as its
 * own feature (rather than nested under /rider or /customer) since both
 * roles use it: riders post pings, customers search nearby riders.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/location")
@RequiredArgsConstructor
public class LocationController {

    private final LocationService locationService;
    private final UserService userService;

    /** POST /api/v1/location/update — single ping. */
    @PostMapping("/update")
    @PreAuthorize("hasAnyRole('RIDER', 'CUSTOMER')")
    public ApiResponse<LocationResponse> updateLocation(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody LocationUpdateRequest request
    ) {
        UUID userId = resolveUserId(principal);
        LocationResponse response = locationService.recordLocation(userId, request);
        return ApiResponse.success(response, "Location recorded.");
    }

    /** POST /api/v1/location/batch — offline-queue flush. */
    @PostMapping("/batch")
    @PreAuthorize("hasAnyRole('RIDER', 'CUSTOMER')")
    public ApiResponse<List<LocationResponse>> updateLocationBatch(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody List<LocationUpdateRequest> requests
    ) {
        UUID userId = resolveUserId(principal);
        List<LocationResponse> response = locationService.recordLocationBatch(userId, requests);
        return ApiResponse.success(response, "Batch of " + response.size() + " location(s) recorded.");
    }

    /**
     * GET /api/v1/location/nearby-riders?lat=&lng=&radiusKm=
     * Customer-facing search — returns online, verified riders nearest first.
     */
    @GetMapping("/nearby-riders")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ApiResponse<List<NearbyRiderResponse>> findNearbyRiders(
            @RequestParam double lat,
            @RequestParam double lng,
            @RequestParam(defaultValue = "5.0") double radiusKm
    ) {
        List<NearbyRiderResponse> riders = locationService.findNearbyRiders(lat, lng, radiusKm);
        return ApiResponse.success(riders, riders.size() + " rider(s) found nearby.");
    }

    /**
     * GET /api/v1/location/ride/{rideId}/route
     * TODO(Week 6): restrict to ride participants once Ride entity exists —
     * currently ADMIN-only since there's no way yet to verify the requester
     * was actually part of this ride.
     */
    @GetMapping("/ride/{rideId}/route")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<LocationResponse>> getRideRoute(@PathVariable UUID rideId) {
        List<LocationResponse> route = locationService.getRouteForRide(rideId);
        return ApiResponse.success(route, "Route retrieved (" + route.size() + " points).");
    }

    private UUID resolveUserId(UserDetails principal) {
        return userService.findEntityByEmail(principal.getUsername()).getId();
    }
}
