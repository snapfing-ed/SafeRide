package com.saferide.backend.ride.dto;

import com.saferide.backend.ride.model.Ride;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class RideResponse {

    private UUID id;
    private UUID customerId;
    private String customerName;
    private UUID riderId;
    private String riderName;
    private UUID vehicleId;
    private Ride.RideStatus status;

    private BigDecimal pickupLatitude;
    private BigDecimal pickupLongitude;
    private String pickupAddress;

    private BigDecimal dropoffLatitude;
    private BigDecimal dropoffLongitude;
    private String dropoffAddress;

    private String cancellationReason;
    private Ride.CancelledBy cancelledBy;

    private Instant startedAt;
    private Instant completedAt;
    private Instant createdAt;

    public static RideResponse from(Ride ride) {
        return RideResponse.builder()
                .id(ride.getId())
                .customerId(ride.getCustomer().getId())
                .customerName(ride.getCustomer().getFirstName() + " " + ride.getCustomer().getLastName())
                .riderId(ride.getRider() != null ? ride.getRider().getId() : null)
                .riderName(ride.getRider() != null
                        ? ride.getRider().getFirstName() + " " + ride.getRider().getLastName()
                        : null)
                .vehicleId(ride.getVehicleId())
                .status(ride.getStatus())
                .pickupLatitude(ride.getPickupLatitude())
                .pickupLongitude(ride.getPickupLongitude())
                .pickupAddress(ride.getPickupAddress())
                .dropoffLatitude(ride.getDropoffLatitude())
                .dropoffLongitude(ride.getDropoffLongitude())
                .dropoffAddress(ride.getDropoffAddress())
                .cancellationReason(ride.getCancellationReason())
                .cancelledBy(ride.getCancelledBy())
                .startedAt(ride.getStartedAt())
                .completedAt(ride.getCompletedAt())
                .createdAt(ride.getCreatedAt())
                .build();
    }
}
