package com.saferide.backend.places.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class PlaceDetailsResponse {
    private String placeId;
    private String name;
    private String formattedAddress;
    private BigDecimal latitude;
    private BigDecimal longitude;
}
