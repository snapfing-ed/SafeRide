package com.saferide.backend.places.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PlacePrediction {
    private String placeId;
    private String description;
}
