package com.saferide.backend.ride.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class FareEstimateResponse {
    private BigDecimal distanceKm;
    private BigDecimal estimatedFare;
}
