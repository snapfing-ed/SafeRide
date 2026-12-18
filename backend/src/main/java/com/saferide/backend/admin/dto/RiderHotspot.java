package com.saferide.backend.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
public class RiderHotspot {
    private UUID riderId;
    private String fullName;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private boolean online;
}
