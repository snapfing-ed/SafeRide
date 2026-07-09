package com.saferide.backend.admin.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SuspendRiderRequest {

    @NotBlank(message = "Suspension reason is required")
    private String reason;
}