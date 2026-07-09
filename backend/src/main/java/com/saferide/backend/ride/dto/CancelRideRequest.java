package com.saferide.backend.ride.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CancelRideRequest {

    @NotBlank(message = "A cancellation reason is required")
    private String reason;
}
