package com.saferide.backend.vehicle.repository;

import com.saferide.backend.vehicle.model.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface VehicleRepository extends JpaRepository<Vehicle, UUID> {

    List<Vehicle> findByRiderProfileId(UUID riderProfileId);

    boolean existsByPlateNumber(String plateNumber);
}
