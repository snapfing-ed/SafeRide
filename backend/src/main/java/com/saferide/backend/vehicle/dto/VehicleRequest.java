package com.saferide.backend.vehicle.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class VehicleRequest {

    @NotBlank(message = "Plate number is required")
    @Size(max = 20, message = "Plate number must not exceed 20 characters")
    private String plateNumber;

    @NotBlank(message = "Make is required")
    @Size(max = 100)
    private String make;

    @NotBlank(message = "Model is required")
    @Size(max = 100)
    private String model;

    @NotNull(message = "Year is required")
    @Min(value = 1980, message = "Year must be 1980 or later")
    @Max(value = 2100, message = "Year must be realistic")
    private Integer year;

    @NotBlank(message = "Color is required")
    @Size(max = 50)
    private String color;
}
