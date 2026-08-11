package com.saferide.backend.ride.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
public class CreateRideRequest {

    @NotNull(message = "Pickup latitude is required")
    @DecimalMin(value = "-90.0", message = "Pickup latitude must be >= -90")
    @DecimalMax(value = "90.0", message = "Pickup latitude must be <= 90")
    private BigDecimal pickupLatitude;

    @NotNull(message = "Pickup longitude is required")
    @DecimalMin(value = "-180.0", message = "Pickup longitude must be >= -180")
    @DecimalMax(value = "180.0", message = "Pickup longitude must be <= 180")
    private BigDecimal pickupLongitude;

    @Size(max = 500)
    private String pickupAddress;

    @DecimalMin(value = "-90.0", message = "Dropoff latitude must be >= -90")
    @DecimalMax(value = "90.0", message = "Dropoff latitude must be <= 90")
    private BigDecimal dropoffLatitude;

    @DecimalMin(value = "-180.0", message = "Dropoff longitude must be >= -180")
    @DecimalMax(value = "180.0", message = "Dropoff longitude must be <= 180")
    private BigDecimal dropoffLongitude;

    @Size(max = 500)
    private String dropoffAddress;

    // Optional -- when present, the ride is offered to this specific rider
    // only, instead of broadcasting to every nearby online rider.
    private UUID riderId;
}
