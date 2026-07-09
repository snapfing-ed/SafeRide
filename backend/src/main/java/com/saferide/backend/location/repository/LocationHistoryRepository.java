package com.saferide.backend.location.repository;

import com.saferide.backend.location.model.LocationHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LocationHistoryRepository extends JpaRepository<LocationHistory, UUID> {

    /**
     * Full route for a completed or in-progress ride, chronological order.
     * Powers GET /rides/{id}/route (Day 5). rideId is a plain UUID field
     * (see LocationHistory javadoc) so no join is needed here.
     */
    List<LocationHistory> findByRideIdOrderByRecordedAtAsc(UUID rideId);

    /**
     * Most recent ping for a given rider, used for rate-limiting: if a rider
     * posts again within the configured minimum interval, the update is
     * rejected (see LocationService.MIN_UPDATE_INTERVAL_SECONDS).
     */
    @Query("""
            SELECT lh FROM LocationHistory lh
            WHERE lh.rider.id = :riderId
            ORDER BY lh.recordedAt DESC
            LIMIT 1
            """)
    Optional<LocationHistory> findMostRecentForRider(@Param("riderId") UUID riderId);
}
