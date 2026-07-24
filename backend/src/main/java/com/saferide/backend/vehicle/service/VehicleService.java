package com.saferide.backend.vehicle.service;

import com.saferide.backend.rider.model.RiderProfile;
import com.saferide.backend.rider.repository.RiderProfileRepository;
import com.saferide.backend.shared.exception.ResourceNotFoundException;
import com.saferide.backend.vehicle.dto.VehicleRequest;
import com.saferide.backend.vehicle.dto.VehicleResponse;
import com.saferide.backend.vehicle.model.Vehicle;
import com.saferide.backend.vehicle.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final RiderProfileRepository riderProfileRepository;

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
}
