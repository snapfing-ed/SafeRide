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
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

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

    /**
     * POST /api/v1/rider/vehicles/{id}/photo
     * Accepts multipart/form-data with a "file" part (image only, no PDF
     * for vehicle photos - reuses FileStorageService's existing type
     * allowlist which already covers JPEG/PNG/WEBP).
     */
    @PostMapping(value = "/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<ApiResponse<VehicleResponse>> uploadPhoto(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable UUID id,
            @RequestPart("file") MultipartFile file
    ) {
        UUID userId = resolveUserId(principal);
        VehicleResponse response = vehicleService.uploadPhoto(userId, id, file);
        return ResponseEntity.ok(ApiResponse.success(response, "Vehicle photo updated."));
    }

    /**
     * DELETE /api/v1/rider/vehicles/{id}
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('''RIDER''')")
    public ResponseEntity<ApiResponse<Void>> deleteVehicle(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable UUID id
    ) {
        UUID userId = resolveUserId(principal);
        vehicleService.deleteVehicle(userId, id);
        return ResponseEntity.ok(ApiResponse.success(null, "Vehicle deleted."));
    }

    private UUID resolveUserId(UserDetails principal) {
        return userService.findEntityByEmail(principal.getUsername()).getId();
    }
}
