package com.saferide.backend.location.dto;

import com.saferide.backend.rider.model.RiderProfile;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
public class NearbyRiderResponse {

    private UUID riderId;
    private String fullName;
    private BigDecimal averageRating;
    private BigDecimal latitude;
    private BigDecimal longitude;

    /** Distance from the search point in kilometers, rounded to 2 decimal places for display. */
    private double distanceKm;

    public static NearbyRiderResponse from(RiderProfile profile, double distanceKm) {
        return NearbyRiderResponse.builder()
                .riderId(profile.getUser().getId())
                .fullName(profile.getUser().getFirstName() + " " + profile.getUser().getLastName())
                .averageRating(profile.getAverageRating())
                .latitude(profile.getLastKnownLatitude())
                .longitude(profile.getLastKnownLongitude())
                .distanceKm(Math.round(distanceKm * 100.0) / 100.0)
                .build();
    }
}
