package com.saferide.backend.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@AllArgsConstructor
public class RegistrationTrendPoint {
    private String weekLabel;
    private long riderCount;
    private long customerCount;
}
