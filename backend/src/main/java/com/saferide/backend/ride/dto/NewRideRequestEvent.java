package com.saferide.backend.ride.dto;

import com.saferide.backend.ride.model.Ride;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Broadcast to /topic/riders/{riderId}/requests when a new ride is requested
 * nearby. Deliberately a slimmer shape than RideResponse — omits the
 * customer's name/contact details, since at this stage the rider hasn't
 * accepted the ride yet and shouldn't see who they're picking up until
 * they do. Full customer info becomes visible via GET /rides/{id} only
 * after acceptRide() succeeds.
 */
@Data
@Builder
public class NewRideRequestEvent {

    private UUID rideId;
    private BigDecimal pickupLatitude;
    private BigDecimal pickupLongitude;
    private String pickupAddress;
    private String dropoffAddress;
    private Instant requestedAt;

    public static NewRideRequestEvent from(Ride ride) {
        return NewRideRequestEvent.builder()
                .rideId(ride.getId())
                .pickupLatitude(ride.getPickupLatitude())
                .pickupLongitude(ride.getPickupLongitude())
                .pickupAddress(ride.getPickupAddress())
                .dropoffAddress(ride.getDropoffAddress())
                .requestedAt(ride.getCreatedAt())
                .build();
    }
}
