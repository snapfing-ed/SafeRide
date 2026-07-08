package com.saferide.backend.admin.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RejectRiderRequest {

    @NotBlank(message = "Rejection reason is required")
    private String reason;
}