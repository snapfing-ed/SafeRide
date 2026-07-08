package com.saferide.backend.rider.repository;

import com.saferide.backend.rider.model.RiderProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RiderProfileRepository extends JpaRepository<RiderProfile, UUID> {

    Optional<RiderProfile> findByUserId(UUID userId);

    boolean existsByUserId(UUID userId);

    boolean existsByLicenseNumber(String licenseNumber);

    List<RiderProfile> findByVerificationStatus(RiderProfile.VerificationStatus status);

    Page<RiderProfile> findByVerificationStatus(RiderProfile.VerificationStatus status, Pageable pageable);

    /**
     * Find online riders within a given radius (kilometres) of a point.
     * Uses the Haversine formula via raw SQL – PostGIS is not required.
     * Switch to ST_Distance if PostGIS is available for better accuracy.
     */
    @Query(value = """
            SELECT rp.*
            FROM rider_profiles rp
            JOIN users u ON u.id = rp.user_id
            WHERE rp.is_online = true
              AND rp.verification_status = 'APPROVED'
              AND u.active = true
              AND u.suspended = false
              AND (
                6371 * acos(
                  cos(radians(:lat)) * cos(radians(0)) *
                  cos(radians(0) - radians(:lng)) +
                  sin(radians(:lat)) * sin(radians(0))
                )
              ) <= :radiusKm
            """, nativeQuery = true)
    List<RiderProfile> findNearbyOnlineRiders(
            @Param("lat") double lat,
            @Param("lng") double lng,
            @Param("radiusKm") double radiusKm
    );
}