package com.saferide.backend.incident.service;

import com.saferide.backend.incident.dto.IncidentReportRequest;
import com.saferide.backend.incident.dto.IncidentReportResponse;
import com.saferide.backend.incident.model.IncidentReport;
import com.saferide.backend.incident.model.IncidentReport.IncidentStatus;
import com.saferide.backend.incident.repository.IncidentReportRepository;
import com.saferide.backend.ride.model.Ride;
import com.saferide.backend.ride.repository.RideRepository;
import com.saferide.backend.shared.exception.ResourceNotFoundException;
import com.saferide.backend.user.model.User;
import com.saferide.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class IncidentService {

    private final IncidentReportRepository incidentRepository;
    private final UserRepository userRepository;
    private final RideRepository rideRepository;

    /**
     * Create a new incident report. ReportedBy = the authenticated user.
     * Optional reportedAgainst, rideId, location, evidenceUrl.
     */
    @Transactional
    public IncidentReportResponse createIncident(UUID reportedById, IncidentReportRequest request) {
        User reporter = userRepository.findById(reportedById)
                .orElseThrow(() -> new ResourceNotFoundException("User", reportedById.toString()));

        User reportedAgainst = null;
        if (request.getReportedAgainstId() != null) {
            reportedAgainst = userRepository.findById(request.getReportedAgainstId())
                    .orElseThrow(() -> new ResourceNotFoundException("User", request.getReportedAgainstId().toString()));
        }

        Ride ride = null;
        if (request.getRideId() != null) {
            ride = rideRepository.findById(request.getRideId())
                    .orElseThrow(() -> new ResourceNotFoundException("Ride", request.getRideId().toString()));
        }

        IncidentReport incident = IncidentReport.builder()
                .reportedBy(reporter)
                .reportedAgainst(reportedAgainst)
                .ride(ride)
                .incidentType(request.getIncidentType())
                .severity(request.getSeverity())
                .description(request.getDescription())
                .incidentLatitude(request.getIncidentLatitude())
                .incidentLongitude(request.getIncidentLongitude())
                .incidentAddress(request.getIncidentAddress())
                .evidenceUrl(request.getEvidenceUrl())
                .status(IncidentStatus.OPEN)
                .build();

        incident = incidentRepository.save(incident);
        log.info("Incident created by user {}: {}", reportedById, incident.getId());
        return IncidentReportResponse.from(incident);
    }

    /**
     * List incidents, optionally filtered by status. Ordered by newest first.
     */
    @Transactional(readOnly = true)
    public Page<IncidentReportResponse> listIncidents(IncidentStatus status, Pageable pageable) {
        Page<IncidentReport> page = (status != null)
                ? incidentRepository.findByStatus(status, pageable)
                : incidentRepository.findAllByOrderByCreatedAtDesc(pageable);

        return page.map(IncidentReportResponse::from);
    }

    /**
     * Get single incident detail.
     */
    @Transactional(readOnly = true)
    public IncidentReportResponse getIncident(UUID incidentId) {
        IncidentReport incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("IncidentReport", incidentId.toString()));
        return IncidentReportResponse.from(incident);
    }

    /**
     * Update incident status. e.g. OPEN -> UNDER_INVESTIGATION -> RESOLVED -> CLOSED.
     * Optional resolutionNotes when resolving.
     */
    @Transactional
    public IncidentReportResponse updateStatus(UUID incidentId, IncidentStatus newStatus, String resolutionNotes, UUID adminId) {
        IncidentReport incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("IncidentReport", incidentId.toString()));

        incident.setStatus(newStatus);
        if (resolutionNotes != null && !resolutionNotes.isBlank()) {
            incident.setResolutionNotes(resolutionNotes);
        }
        if (newStatus == IncidentStatus.RESOLVED || newStatus == IncidentStatus.CLOSED) {
            incident.setResolvedAt(Instant.now());
        }
        // Optionally assign to admin (caller)
        if (adminId != null) {
            User admin = userRepository.findById(adminId)
                    .orElseThrow(() -> new ResourceNotFoundException("User", adminId.toString()));
            incident.setAssignedTo(admin);
        }

        incident = incidentRepository.save(incident);
        log.info("Incident {} status updated to {} by admin {}", incidentId, newStatus, adminId);
        return IncidentReportResponse.from(incident);
    }

    /**
     * Assign incident to a specific admin.
     */
    @Transactional
    public IncidentReportResponse assignIncident(UUID incidentId, UUID assignToUserId) {
        IncidentReport incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("IncidentReport", incidentId.toString()));
        User assignee = userRepository.findById(assignToUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User", assignToUserId.toString()));
        incident.setAssignedTo(assignee);
        incident = incidentRepository.save(incident);
        return IncidentReportResponse.from(incident);
    }
}
