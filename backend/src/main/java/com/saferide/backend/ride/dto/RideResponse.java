package com.saferide.backend.ride.dto;

import com.saferide.backend.ride.model.Ride;
import com.saferide.backend.vehicle.model.Vehicle;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@Builder(toBuilder = true)
public class RideResponse {

    private UUID id;
    private UUID customerId;
    private String customerName;
    private UUID riderId;
    private String riderName;
    private String riderPhoneNumber;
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
    private BigDecimal fareAmount;
    private BigDecimal distanceKm;

    private String vehicleMake;
    private String vehicleModel;
    private String vehiclePlateNumber;
    private String vehicleColor;
    private String vehiclePhotoUrl;

    public static RideResponse from(Ride ride) {
        return RideResponse.builder()
                .id(ride.getId())
                .customerId(ride.getCustomer().getId())
                .customerName(ride.getCustomer().getFirstName() + " " + ride.getCustomer().getLastName())
                .riderId(ride.getRider() != null ? ride.getRider().getId() : null)
                .riderName(ride.getRider() != null
                        ? ride.getRider().getFirstName() + " " + ride.getRider().getLastName()
                        : null)
                .riderPhoneNumber(ride.getRider() != null ? ride.getRider().getPhoneNumber() : null)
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
                .fareAmount(ride.getFareAmount())
                .distanceKm(ride.getDistanceKm())
                .build();
    }

    /**
     * Used only where vehicle details are actually displayed (Trip Details).
     * Ride.vehicleId is a plain UUID with no FK (Week 6 deliberate deferral),
     * so enrichment is opt-in per call site rather than looked up on every
     * lifecycle event and WebSocket broadcast.
     */
    public static RideResponse from(Ride ride, Vehicle vehicle) {
        RideResponse response = from(ride);
        if (vehicle == null) {
            return response;
        }
        return response.toBuilder()
                .vehicleMake(vehicle.getMake())
                .vehicleModel(vehicle.getModel())
                .vehiclePlateNumber(vehicle.getPlateNumber())
                .vehicleColor(vehicle.getColor())
                .vehiclePhotoUrl(vehicle.getPhotoUrl())
                .build();
    }
}
