package com.saferide.backend.pricing.model;

import com.saferide.backend.shared.model.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "fare_tiers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FareTier extends BaseEntity {

    @Column(name = "min_distance_km", nullable = false, precision = 6, scale = 2)
    private BigDecimal minDistanceKm;

    /** Null means "and above" -- the open-ended top tier. */
    @Column(name = "max_distance_km", precision = 6, scale = 2)
    private BigDecimal maxDistanceKm;

    @Column(name = "base_fare", nullable = false, precision = 8, scale = 2)
    private BigDecimal baseFare;

    @Column(name = "per_km_rate", nullable = false, precision = 8, scale = 2)
    private BigDecimal perKmRate;

    @Column(name = "active", nullable = false)
    @Builder.Default
    private boolean active = true;
}
