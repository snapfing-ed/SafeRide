package com.saferide.backend.incident.repository;

import com.saferide.backend.incident.model.IncidentReport;
import com.saferide.backend.incident.model.IncidentReport.IncidentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface IncidentReportRepository extends JpaRepository<IncidentReport, UUID> {

    Page<IncidentReport> findByStatus(IncidentStatus status, Pageable pageable);

    Page<IncidentReport> findAllByOrderByCreatedAtDesc(Pageable pageable);

    long countByStatus(IncidentStatus status);
}
