package com.saferide.backend.admin.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AdminStatisticsResponse {

    private long totalRiders;
    private long totalCustomers;
    private long pendingVerification;
    private long approvedRiders;
    private long onlineRiders;
}