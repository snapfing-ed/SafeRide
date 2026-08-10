package com.saferide.backend.pricing.repository;

import com.saferide.backend.pricing.model.FareTier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

public interface FareTierRepository extends JpaRepository<FareTier, java.util.UUID> {

    @Query("""
            SELECT t FROM FareTier t
            WHERE t.active = true
              AND t.minDistanceKm <= :distanceKm
              AND (t.maxDistanceKm IS NULL OR t.maxDistanceKm >= :distanceKm)
            ORDER BY t.minDistanceKm DESC
            """)
    Optional<FareTier> findApplicableTier(@Param("distanceKm") BigDecimal distanceKm);
}
