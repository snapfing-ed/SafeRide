package com.saferide.backend.incident.dto;

import com.saferide.backend.incident.model.IncidentReport;
import com.saferide.backend.incident.model.IncidentReport.IncidentStatus;
import com.saferide.backend.incident.model.IncidentReport.IncidentType;
import com.saferide.backend.incident.model.IncidentReport.Severity;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class IncidentReportResponse {
    private UUID id;
    private UUID rideId;
    private UUID reportedByUserId;
    private String reportedByName;
    private UUID reportedAgainstUserId;
    private String reportedAgainstName;
    private IncidentType incidentType;
    private Severity severity;
    private String description;
    private BigDecimal incidentLatitude;
    private BigDecimal incidentLongitude;
    private String incidentAddress;
    private String evidenceUrl;
    private IncidentStatus status;
    private UUID assignedToUserId;
    private String assignedToName;
    private String resolutionNotes;
    private Instant resolvedAt;
    private boolean authorityNotified;
    private Instant authorityNotifiedAt;
    private Instant createdAt;

    public static IncidentReportResponse from(IncidentReport incident) {
        return IncidentReportResponse.builder()
                .id(incident.getId())
                .rideId(incident.getRide() != null ? incident.getRide().getId() : null)
                .reportedByUserId(incident.getReportedBy().getId())
                .reportedByName(incident.getReportedBy().getFirstName() + " " + incident.getReportedBy().getLastName())
                .reportedAgainstUserId(incident.getReportedAgainst() != null ? incident.getReportedAgainst().getId() : null)
                .reportedAgainstName(incident.getReportedAgainst() != null
                        ? incident.getReportedAgainst().getFirstName() + " " + incident.getReportedAgainst().getLastName()
                        : null)
                .incidentType(incident.getIncidentType())
                .severity(incident.getSeverity())
                .description(incident.getDescription())
                .incidentLatitude(incident.getIncidentLatitude())
                .incidentLongitude(incident.getIncidentLongitude())
                .incidentAddress(incident.getIncidentAddress())
                .evidenceUrl(incident.getEvidenceUrl())
                .status(incident.getStatus())
                .assignedToUserId(incident.getAssignedTo() != null ? incident.getAssignedTo().getId() : null)
                .assignedToName(incident.getAssignedTo() != null
                        ? incident.getAssignedTo().getFirstName() + " " + incident.getAssignedTo().getLastName()
                        : null)
                .resolutionNotes(incident.getResolutionNotes())
                .resolvedAt(incident.getResolvedAt())
                .authorityNotified(incident.isAuthorityNotified())
                .authorityNotifiedAt(incident.getAuthorityNotifiedAt())
                .createdAt(incident.getCreatedAt())
                .build();
    }
}
