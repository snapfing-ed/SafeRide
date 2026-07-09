package com.saferide.backend.location.dto;

import com.saferide.backend.location.model.LocationHistory;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class LocationResponse {

    private UUID id;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private BigDecimal accuracy;
    private UUID rideId;
    private Instant recordedAt;

    public static LocationResponse from(LocationHistory lh) {
        return LocationResponse.builder()
                .id(lh.getId())
                .latitude(lh.getLatitude())
                .longitude(lh.getLongitude())
                .accuracy(lh.getAccuracy())
                .rideId(lh.getRideId())
                .recordedAt(lh.getRecordedAt())
                .build();
    }
}
