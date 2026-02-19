CREATE TABLE incident_reports (
    id BIGSERIAL PRIMARY KEY,
    ride_id BIGINT REFERENCES rides(id),
    reported_by BIGINT NOT NULL REFERENCES users(id),
    reported_against BIGINT REFERENCES users(id),

    -- Type of incident
    incident_type VARCHAR(50) NOT NULL
        CHECK (incident_type IN (
            'RECKLESS_RIDING',
            'ABDUCTION_OF_CUSTOMER',
            'ABDUCTION_OF_RIDER',
            'ASSAULT',
            'THEFT',
            'ROUTE_DEVIATION',
            'HARASSMENT',
            'ACCIDENT',
            'IMPERSONATION',
            'OTHER'
        )),

    -- Severity so admin can prioritize
    severity VARCHAR(10) NOT NULL DEFAULT 'MEDIUM'
        CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),

    description TEXT NOT NULL,

    -- Location where incident occurred
    incident_latitude DECIMAL(10,8),
    incident_longitude DECIMAL(11,8),
    incident_address VARCHAR(500),

    -- Evidence (photo/video URL uploaded by reporter)
    evidence_url VARCHAR(500),

    status VARCHAR(20) NOT NULL DEFAULT 'OPEN'
        CHECK (status IN ('OPEN', 'UNDER_INVESTIGATION', 'RESOLVED', 'CLOSED')),

    assigned_to BIGINT REFERENCES users(id),
    resolution_notes TEXT,
    resolved_at TIMESTAMP,

    -- Authority notified flag for serious incidents
    authority_notified BOOLEAN NOT NULL DEFAULT FALSE,
    authority_notified_at TIMESTAMP,

    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_incident_reports_ride_id ON incident_reports(ride_id);
CREATE INDEX idx_incident_reports_reported_by ON incident_reports(reported_by);
CREATE INDEX idx_incident_reports_status ON incident_reports(status);
CREATE INDEX idx_incident_reports_incident_type ON incident_reports(incident_type);
CREATE INDEX idx_incident_reports_severity ON incident_reports(severity);