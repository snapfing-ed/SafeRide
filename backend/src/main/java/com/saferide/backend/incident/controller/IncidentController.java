package com.saferide.backend.incident.controller;

import com.saferide.backend.incident.dto.IncidentReportRequest;
import com.saferide.backend.incident.dto.IncidentReportResponse;
import com.saferide.backend.incident.model.IncidentReport.IncidentStatus;
import com.saferide.backend.incident.service.IncidentService;
import com.saferide.backend.shared.dto.ApiResponse;
import com.saferide.backend.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Incident reporting and management.
 * All endpoints under /api/v1/admin/incidents/** — ROLE_ADMIN only.
 */
@RestController
@RequestMapping("/api/v1/admin/incidents")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class IncidentController {

    private final IncidentService incidentService;
    private final UserService userService;

    /**
     * GET /api/v1/admin/incidents?status=OPEN&page=0&size=20
     * List all incidents, optionally filtered by status.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<Page<IncidentReportResponse>>> listIncidents(
            @RequestParam(required = false) IncidentStatus status,
            Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                incidentService.listIncidents(status, pageable),
                "Incidents retrieved."));
    }

    /**
     * GET /api/v1/admin/incidents/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<IncidentReportResponse>> getIncident(
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                incidentService.getIncident(id),
                "Incident detail retrieved."));
    }

    /**
     * POST /api/v1/admin/incidents
     * Body: IncidentReportRequest
     * Reporter is the authenticated admin (for now). Later, customers/riders
     * may also report through their own endpoints.
     */
    @PostMapping
    public ResponseEntity<ApiResponse<IncidentReportResponse>> createIncident(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody IncidentReportRequest request
    ) {
        UUID reporterId = userService.findEntityByEmail(principal.getUsername()).getId();
        IncidentReportResponse response = incidentService.createIncident(reporterId, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Incident reported successfully."));
    }

    /**
     * PATCH /api/v1/admin/incidents/{id}/status
     * Body: { "status": "UNDER_INVESTIGATION", "resolutionNotes": "..." }
     * For status transitions.
     */
    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<IncidentReportResponse>> updateStatus(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable UUID id,
            @RequestParam IncidentStatus status,
            @RequestParam(required = false) String resolutionNotes
    ) {
        UUID adminId = userService.findEntityByEmail(principal.getUsername()).getId();
        IncidentReportResponse response = incidentService.updateStatus(id, status, resolutionNotes, adminId);
        return ResponseEntity.ok(ApiResponse.success(response, "Incident status updated."));
    }

    /**
     * POST /api/v1/admin/incidents/{id}/assign
     * Body: { "assignToUserId": "uuid" }
     */
    @PostMapping("/{id}/assign")
    public ResponseEntity<ApiResponse<IncidentReportResponse>> assignIncident(
            @PathVariable UUID id,
            @RequestParam UUID assignToUserId
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                incidentService.assignIncident(id, assignToUserId),
                "Incident assigned."));
    }
}
