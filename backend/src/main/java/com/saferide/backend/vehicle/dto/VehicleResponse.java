package com.saferide.backend.vehicle.dto;

import com.saferide.backend.vehicle.model.Vehicle;
import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
public class VehicleResponse {

    private UUID id;
    private String plateNumber;
    private String make;
    private String model;
    private int year;
    private String color;
    private boolean active;
    private String photoUrl;

    public static VehicleResponse from(Vehicle v) {
        return VehicleResponse.builder()
                .id(v.getId())
                .plateNumber(v.getPlateNumber())
                .make(v.getMake())
                .model(v.getModel())
                .year(v.getYear())
                .color(v.getColor())
                .active(v.isActive())
                .photoUrl(v.getPhotoUrl())
                .build();
    }
}
