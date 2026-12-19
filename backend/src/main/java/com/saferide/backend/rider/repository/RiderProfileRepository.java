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
    Page<RiderProfile> findByVerificationStatusIn(java.util.Collection<RiderProfile.VerificationStatus> statuses, Pageable pageable);

    // ─── Stats ────────────────────────────────────────────────────────────
    long countByVerificationStatus(RiderProfile.VerificationStatus status);

    long countByOnlineTrue();

    /**
     * Find online, verified, active riders within {@code radiusKm} of a point,
     * ordered nearest-first. Uses the Haversine formula against each rider's
     * cached last-known position (last_known_latitude/longitude columns
     * added on rider_profiles by the V10 migration, populated by
     * LocationService on every location ping — see location/ package,
     * Week 5). Riders who have never posted a location (NULL lat/lng) are
     * excluded, not treated as being at (0,0).
     */
    @Query(value = """
            SELECT * FROM (
              SELECT rp.*,
                (6371 * acos(
                  LEAST(1.0, GREATEST(-1.0,
                    cos(radians(:lat)) * cos(radians(rp.last_known_latitude)) *
                    cos(radians(rp.last_known_longitude) - radians(:lng)) +
                    sin(radians(:lat)) * sin(radians(rp.last_known_latitude))
                  ))
                )) AS distance_km
              FROM rider_profiles rp
              JOIN users u ON u.id = rp.user_id
              WHERE rp.is_online = true
                AND rp.verification_status = 'APPROVED'
                AND u.active = true
                AND u.suspended = false
                AND rp.last_known_latitude IS NOT NULL
                AND rp.last_known_longitude IS NOT NULL
            ) AS nearby
            WHERE distance_km <= :radiusKm
            ORDER BY distance_km ASC
            """, nativeQuery = true)
    List<RiderProfile> findNearbyOnlineRiders(
            @Param("lat") double lat,
            @Param("lng") double lng,
            @Param("radiusKm") double radiusKm
    );

    /**
     * All riders with a cached last-known position, for the admin
     * hotspot heatmap. Unlike findNearbyOnlineRiders, this is not
     * distance-bounded or online-only -- the heatmap should show every
     * rider who has ever reported a position, so admins can see coverage
     * gaps as well as current activity.
     */
    @Query(value = """
            SELECT rp.id AS rider_id,
                   u.first_name AS first_name,
                   u.last_name AS last_name,
                   rp.last_known_latitude AS latitude,
                   rp.last_known_longitude AS longitude,
                   rp.is_online AS online
            FROM rider_profiles rp
            JOIN users u ON u.id = rp.user_id
            WHERE rp.last_known_latitude IS NOT NULL
              AND rp.last_known_longitude IS NOT NULL
            """, nativeQuery = true)
    List<Object[]> findRiderPositionsForHeatmap();
}
