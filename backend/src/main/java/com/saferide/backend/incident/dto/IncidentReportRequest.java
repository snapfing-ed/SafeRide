package com.saferide.backend.incident.dto;

import com.saferide.backend.incident.model.IncidentReport.IncidentType;
import com.saferide.backend.incident.model.IncidentReport.Severity;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
public class IncidentReportRequest {

    private UUID rideId;

    private UUID reportedAgainstId;

    @NotNull(message = "Incident type is required")
    private IncidentType incidentType;

    private Severity severity = Severity.MEDIUM;

    @NotNull(message = "Description is required")
    @Size(min = 5, max = 2000, message = "Description must be between 5 and 2000 characters")
    private String description;

    private BigDecimal incidentLatitude;

    private BigDecimal incidentLongitude;

    private String incidentAddress;

    private String evidenceUrl;
}
