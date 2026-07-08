package com.saferide.backend.rider.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Request body for POST /api/v1/riders/register
 *
 * The authenticated user's ID is taken from the JWT — not from this body —
 * so callers cannot register a profile on behalf of another user.
 */
@Data
public class RiderRegistrationRequest {

    @NotBlank(message = "License number is required")
    @Size(max = 100, message = "License number must not exceed 100 characters")
    private String licenseNumber;
}