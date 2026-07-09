package com.saferide.backend.location.model;

import com.saferide.backend.user.model.User;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Append-only GPS ping log. Every location update a rider's phone sends is
 * recorded here permanently (subject to a future retention policy — see
 * notes in LocationService) and used for:
 *   - Reconstructing a completed ride's route (GET /rides/{id}/route, Week 6)
 *   - Admin/authority incident investigation (Week 19)
 *
 * Deliberately does NOT extend BaseEntity: the location_history table
 * (V5 migration) has no created_at/updated_at/version columns, only
 * recorded_at. Since ddl-auto is "validate" (schema is never auto-generated),
 * the entity must match the table exactly or the app fails to start.
 *
 * rider_id references users(id), not rider_profiles(id) — a location ping
 * is tied to the authenticated user, independent of whether they currently
 * hold a rider profile.
 */
@Entity
@Table(name = "location_history")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LocationHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rider_id", nullable = false)
    private User rider;

    /**
     * Nullable — populated when this ping was recorded during an active ride.
     * Stored as a plain UUID (not a JPA @ManyToOne to a Ride entity) because
     * the ride/ feature package doesn't exist yet (Week 6). The DB-level FK
     * constraint to rides(id) already exists per the V5 migration; once
     * Ride.java is built in Week 6, this can be upgraded to a real
     * relationship without a schema change.
     */
    @Column(name = "ride_id")
    private UUID rideId;

    @Column(nullable = false, precision = 10, scale = 8)
    private BigDecimal latitude;

    @Column(nullable = false, precision = 11, scale = 8)
    private BigDecimal longitude;

    /** GPS accuracy radius in meters, as reported by the device. Nullable — not every client SDK provides it. */
    @Column(precision = 6, scale = 2)
    private BigDecimal accuracy;

    @Column(name = "recorded_at", nullable = false)
    @Builder.Default
    private Instant recordedAt = Instant.now();
}
