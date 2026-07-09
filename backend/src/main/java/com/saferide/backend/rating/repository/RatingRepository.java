package com.saferide.backend.rating.repository;

import com.saferide.backend.rating.model.Rating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface RatingRepository extends JpaRepository<Rating, UUID> {

    // Backs the "one rating per ride" rule alongside the DB's UNIQUE constraint
    // on ride_id (V6 migration) — belt and suspenders against a double-submit race.
    boolean existsByRideId(UUID rideId);

    @Query("SELECT AVG(r.score) FROM Rating r WHERE r.rider.id = :riderId")
    Double findAverageScoreByRiderId(@Param("riderId") UUID riderId);

    @Query("SELECT COUNT(r) FROM Rating r WHERE r.rider.id = :riderId")
    long countByRiderId(@Param("riderId") UUID riderId);
}
