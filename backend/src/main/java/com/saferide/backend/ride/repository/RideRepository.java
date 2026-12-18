package com.saferide.backend.ride.repository;

import com.saferide.backend.ride.model.Ride;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface RideRepository extends JpaRepository<Ride, UUID> {

    boolean existsByCustomerIdAndStatusIn(UUID customerId, List<Ride.RideStatus> statuses);
    long countByCustomerIdAndStatus(UUID customerId, Ride.RideStatus status);

    boolean existsByRiderIdAndStatusIn(UUID riderId, List<Ride.RideStatus> statuses);
    long countByRiderIdAndStatus(UUID riderId, Ride.RideStatus status);

    /**
     * Rider's earnings for rides completed on/after startOfDay. Recomputed
     * live from rides.fare_amount every call -- same "no stored counter"
     * pattern as RatingService's plain-mean recompute, so it can never
     * drift out of sync with actual completed rides. COALESCE guards the
     * zero-completed-rides-today case, where SUM() would otherwise be NULL.
     */
    @Query(value = """
            SELECT COALESCE(SUM(fare_amount), 0) FROM rides
            WHERE rider_id = :riderId AND status = 'COMPLETED' AND completed_at >= :startOfDay
            """, nativeQuery = true)
    BigDecimal sumTodayEarnings(@Param("riderId") UUID riderId, @Param("startOfDay") Instant startOfDay);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE rides SET rider_id = :riderId, status = 'ACCEPTED', updated_at = NOW()
            WHERE id = :rideId AND status = 'REQUESTED'
            """, nativeQuery = true)
    int acceptRideIfAvailable(@Param("rideId") UUID rideId, @Param("riderId") UUID riderId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE rides SET status = 'IN_PROGRESS', started_at = NOW(), updated_at = NOW()
            WHERE id = :rideId AND rider_id = :riderId AND status = 'ACCEPTED'
            """, nativeQuery = true)
    int startRideIfAccepted(@Param("rideId") UUID rideId, @Param("riderId") UUID riderId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE rides SET status = 'COMPLETED', completed_at = NOW(), updated_at = NOW()
            WHERE id = :rideId AND rider_id = :riderId AND status = 'IN_PROGRESS'
            """, nativeQuery = true)
    int completeRideIfInProgress(@Param("rideId") UUID rideId, @Param("riderId") UUID riderId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE rides SET status = 'EXPIRED', updated_at = NOW()
            WHERE id = :rideId AND status = 'REQUESTED'
            """, nativeQuery = true)
    int expireRideIfRequested(@Param("rideId") UUID rideId);

    @Query(value = """
            SELECT id FROM rides
            WHERE status = 'REQUESTED' AND created_at < :cutoff
            """, nativeQuery = true)
    List<UUID> findStaleRequestedRideIds(@Param("cutoff") Instant cutoff);

    @Query("""
            SELECT r FROM Ride r
            WHERE (r.customer.id = :userId OR r.rider.id = :userId)
            AND r.status IN :statuses
            ORDER BY r.createdAt DESC
            """)
    List<Ride> findActiveRidesForUser(@Param("userId") UUID userId,
                                        @Param("statuses") List<Ride.RideStatus> statuses);

    /**
     * All rides currently in an active state platform-wide, for admin
     * monitoring -- unlike findActiveRidesForUser, this is intentionally
     * NOT scoped to a customer or rider, since an admin needs visibility
     * across every in-flight ride, not just their own.
     */
    @Query("""
            SELECT r FROM Ride r
            WHERE r.status IN :statuses
            ORDER BY r.createdAt DESC
            """)
    List<Ride> findAllActiveRides(@Param("statuses") List<Ride.RideStatus> statuses);

    /**
     * Full history for a user (as customer or rider), optionally bounded by
     * a date range. :from/:to may be null — the OR-null pattern lets one
     * query serve "all history", "since X", "before Y", and "between X-Y"
     * without four separate repository methods.
     */
    // from/to are always non-null by the time they reach here — RideService
    // defaults them (Instant.EPOCH / Instant.now()) before calling this, since
    // Postgres can't infer a bind parameter's type when its only use is "? IS NULL".
    @Query("""
            SELECT r FROM Ride r
            WHERE (r.customer.id = :userId OR r.rider.id = :userId)
            AND r.createdAt BETWEEN :from AND :to
            ORDER BY r.createdAt DESC
            """)
    Page<Ride> findHistoryForUser(@Param("userId") UUID userId,
                                    @Param("from") Instant from,
                                    @Param("to") Instant to,
                                    Pageable pageable);

    /**
     * Daily ride count + revenue for the last :days days, for the admin
     * analytics dashboard (RideTrendsChart / RevenueTrendsChart). Only
     * COMPLETED rides count toward revenue; all statuses count toward
     * rideCount so cancellation/expiry rate is visible in the raw trend.
     */
    @Query(value = """
            SELECT DATE(created_at) AS day,
                   COUNT(*) AS ride_count,
                   COALESCE(SUM(CASE WHEN status = 'COMPLETED' THEN fare_amount ELSE 0 END), 0) AS revenue
            FROM rides
            WHERE created_at >= NOW() - (CAST(:days AS text) || ' days')::interval
            GROUP BY DATE(created_at)
            ORDER BY day ASC
            """, nativeQuery = true)
    List<Object[]> findDailyRideTrends(@Param("days") int days);

    /**
     * All rides platform-wide, optionally filtered by status, within a date
     * range -- for admin Trip Report exports. Unlike findHistoryForUser,
     * intentionally not scoped to any customer/rider. :status may be null
     * to mean "any status"; from/to are always non-null by the time they
     * reach here (same EPOCH/now() default pattern as getHistory()).
     */
    @Query("""
            SELECT r FROM Ride r
            WHERE (:status IS NULL OR r.status = :status)
            AND r.createdAt BETWEEN :from AND :to
            ORDER BY r.createdAt DESC
            """)
    Page<Ride> findAllRidesForAdmin(@Param("status") Ride.RideStatus status,
                                      @Param("from") Instant from,
                                      @Param("to") Instant to,
                                      Pageable pageable);
}
