package com.saferide.backend.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@AllArgsConstructor
public class RideTrendPoint {
    private LocalDate day;
    private long rideCount;
    private BigDecimal revenue;
}
