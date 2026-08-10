package com.saferide.backend.places.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class EtaResponse {
    private int distanceMeters;
    private String distanceText;
    private int durationSeconds;
    private String durationText;
}
