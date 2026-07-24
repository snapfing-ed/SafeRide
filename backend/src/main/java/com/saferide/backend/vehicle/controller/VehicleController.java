package com.saferide.backend.vehicle.controller;

import com.saferide.backend.shared.dto.ApiResponse;
import com.saferide.backend.user.service.UserService;
import com.saferide.backend.vehicle.dto.VehicleRequest;
import com.saferide.backend.vehicle.dto.VehicleResponse;
import com.saferide.backend.vehicle.service.VehicleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/rider/vehicles")
@RequiredArgsConstructor
public class VehicleController {

    private final VehicleService vehicleService;
    private final UserService userService;

    @PostMapping
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<ApiResponse<VehicleResponse>> addVehicle(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody VehicleRequest request
    ) {
        UUID userId = resolveUserId(principal);
        VehicleResponse response = vehicleService.addVehicle(userId, request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Vehicle added."));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('RIDER', 'ADMIN')")
    public ResponseEntity<ApiResponse<List<VehicleResponse>>> getVehicles(
            @AuthenticationPrincipal UserDetails principal
    ) {
        UUID userId = resolveUserId(principal);
        return ResponseEntity.ok(ApiResponse.success(
                vehicleService.getVehicles(userId), "Vehicles retrieved."));
    }

    private UUID resolveUserId(UserDetails principal) {
        return userService.findEntityByEmail(principal.getUsername()).getId();
    }
}
