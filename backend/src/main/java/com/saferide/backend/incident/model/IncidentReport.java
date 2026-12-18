package com.saferide.backend.incident.model;

import com.saferide.backend.shared.model.BaseEntity;
import com.saferide.backend.ride.model.Ride;
import com.saferide.backend.user.model.User;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "incident_reports")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IncidentReport extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ride_id")
    private Ride ride;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reported_by", nullable = false)
    private User reportedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reported_against")
    private User reportedAgainst;

    @Enumerated(EnumType.STRING)
    @Column(name = "incident_type", nullable = false, length = 50)
    private IncidentType incidentType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    @Builder.Default
    private Severity severity = Severity.MEDIUM;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "incident_latitude", precision = 10, scale = 8)
    private BigDecimal incidentLatitude;

    @Column(name = "incident_longitude", precision = 11, scale = 8)
    private BigDecimal incidentLongitude;

    @Column(name = "incident_address", length = 500)
    private String incidentAddress;

    @Column(name = "evidence_url", length = 500)
    private String evidenceUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private IncidentStatus status = IncidentStatus.OPEN;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to")
    private User assignedTo;

    @Column(name = "resolution_notes", columnDefinition = "TEXT")
    private String resolutionNotes;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "authority_notified", nullable = false)
    @Builder.Default
    private boolean authorityNotified = false;

    @Column(name = "authority_notified_at")
    private Instant authorityNotifiedAt;

    public enum IncidentType {
        RECKLESS_RIDING,
        ABDUCTION_OF_CUSTOMER,
        ABDUCTION_OF_RIDER,
        ASSAULT,
        THEFT,
        ROUTE_DEVIATION,
        HARASSMENT,
        ACCIDENT,
        IMPERSONATION,
        OTHER
    }

    public enum Severity {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    public enum IncidentStatus {
        OPEN, UNDER_INVESTIGATION, RESOLVED, CLOSED
    }
}
