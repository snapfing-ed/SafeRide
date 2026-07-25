package com.saferide.backend.vehicle.service;

import com.saferide.backend.document.service.FileStorageService;
import com.saferide.backend.rider.model.RiderProfile;
import com.saferide.backend.rider.repository.RiderProfileRepository;
import com.saferide.backend.shared.exception.ResourceNotFoundException;
import com.saferide.backend.vehicle.dto.VehicleRequest;
import com.saferide.backend.vehicle.dto.VehicleResponse;
import com.saferide.backend.vehicle.model.Vehicle;
import com.saferide.backend.vehicle.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final RiderProfileRepository riderProfileRepository;
    private final FileStorageService fileStorageService;

    @Transactional
    public VehicleResponse addVehicle(UUID userId, VehicleRequest request) {
        RiderProfile profile = riderProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("RiderProfile", userId.toString()));

        if (vehicleRepository.existsByPlateNumber(request.getPlateNumber())) {
            throw new IllegalArgumentException("A vehicle with this plate number is already registered.");
        }

        Vehicle vehicle = Vehicle.builder()
                .riderProfile(profile)
                .plateNumber(request.getPlateNumber().toUpperCase().trim())
                .make(request.getMake().trim())
                .model(request.getModel().trim())
                .year(request.getYear())
                .color(request.getColor().trim())
                .active(true)
                .build();

        vehicle = vehicleRepository.save(vehicle);
        log.info("Vehicle {} added for rider {}", vehicle.getPlateNumber(), userId);
        return VehicleResponse.from(vehicle);
    }

    @Transactional(readOnly = true)
    public List<VehicleResponse> getVehicles(UUID userId) {
        RiderProfile profile = riderProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("RiderProfile", userId.toString()));

        return vehicleRepository.findByRiderProfileId(profile.getId())
                .stream()
                .map(VehicleResponse::from)
                .toList();
    }

    /**
     * Delete a vehicle. Ownership is verified before deletion - a rider
     * can only delete their own vehicles. If the vehicle has a photo,
     * the stored file is cleaned up too so orphaned files do not
     * accumulate on disk.
     */
    @Transactional
    public void deleteVehicle(UUID userId, UUID vehicleId) {
        RiderProfile profile = riderProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("RiderProfile", userId.toString()));

        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle", vehicleId.toString()));

        if (!vehicle.getRiderProfile().getId().equals(profile.getId())) {
            throw new AccessDeniedException("This vehicle does not belong to you.");
        }

        if (vehicle.getPhotoUrl() != null) {
            fileStorageService.delete(vehicle.getPhotoUrl());
        }

        vehicleRepository.delete(vehicle);
        log.info("Vehicle {} deleted by rider {}", vehicle.getPlateNumber(), userId);
    }

    /**
     * Upload or replace a vehicle's photo. Ownership is checked (vehicle must
     * belong to the calling rider) before any file operation, same pattern
     * RiderService uses for document uploads.
     */
    @Transactional
    public VehicleResponse uploadPhoto(UUID userId, UUID vehicleId, MultipartFile file) {
        RiderProfile profile = riderProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("RiderProfile", userId.toString()));

        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle", vehicleId.toString()));

        if (!vehicle.getRiderProfile().getId().equals(profile.getId())) {
            throw new AccessDeniedException("This vehicle does not belong to you.");
        }

        if (vehicle.getPhotoUrl() != null) {
            fileStorageService.delete(vehicle.getPhotoUrl());
        }

        String storedPath = fileStorageService.store(file, "vehicles");
        vehicle.setPhotoUrl(storedPath);
        vehicle = vehicleRepository.save(vehicle);

        log.info("Vehicle {} photo updated for rider {}", vehicle.getPlateNumber(), userId);
        return VehicleResponse.from(vehicle);
    }
}
