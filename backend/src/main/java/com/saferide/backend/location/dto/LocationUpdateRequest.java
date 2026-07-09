package com.saferide.backend.location.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Payload for POST /api/v1/location/update.
 * Latitude/longitude bounds are real-world limits, not app-specific —
 * rejects obviously corrupt GPS data before it ever reaches the database.
 */
@Data
public class LocationUpdateRequest {

    @NotNull(message = "Latitude is required")
    @DecimalMin(value = "-90.0", message = "Latitude must be >= -90")
    @DecimalMax(value = "90.0", message = "Latitude must be <= 90")
    private BigDecimal latitude;

    @NotNull(message = "Longitude is required")
    @DecimalMin(value = "-180.0", message = "Longitude must be >= -180")
    @DecimalMax(value = "180.0", message = "Longitude must be <= 180")
    private BigDecimal longitude;

    /** Device-reported GPS accuracy radius in meters. Optional, but pings above the configured threshold are rejected — see LocationService. */
    private BigDecimal accuracy;

    /** Set only when this ping occurs during an active ride. */
    private UUID rideId;
}
