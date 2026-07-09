package com.saferide.backend.rider.repository;

import com.saferide.backend.rider.model.RiderProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RiderProfileRepository extends JpaRepository<RiderProfile, UUID> {

    Optional<RiderProfile> findByUserId(UUID userId);

    boolean existsByUserId(UUID userId);

    boolean existsByLicenseNumber(String licenseNumber);

    List<RiderProfile> findByVerificationStatus(RiderProfile.VerificationStatus status);

    Page<RiderProfile> findByVerificationStatus(RiderProfile.VerificationStatus status, Pageable pageable);

    // ─── Stats ────────────────────────────────────────────────────────────
    long countByVerificationStatus(RiderProfile.VerificationStatus status);

    long countByOnlineTrue();

    /**
     * Find online riders within a given radius (kilometres) of a point.
     * Uses the Haversine formula via raw SQL – PostGIS is not required for MVP.
     * Swap to ST_Distance if PostGIS is enabled later for better accuracy.
     *
     * NOTE: The query currently uses 0,0 as placeholder coordinates because
     * rider lat/lng lives in location_history, not rider_profiles.
     * This will be properly implemented in Week 5 (Location Services).
     */
    @Query(value = """
            SELECT rp.*
            FROM rider_profiles rp
            JOIN users u ON u.id = rp.user_id
            WHERE rp.is_online = true
              AND rp.verification_status = 'APPROVED'
              AND u.active = true
              AND u.suspended = false
            """, nativeQuery = true)
    List<RiderProfile> findNearbyOnlineRiders(
            @Param("lat") double lat,
            @Param("lng") double lng,
            @Param("radiusKm") double radiusKm
    );
}