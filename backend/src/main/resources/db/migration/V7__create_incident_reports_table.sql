CREATE TABLE incident_reports (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ride_id UUID REFERENCES rides(id),
    reported_by UUID NOT NULL REFERENCES users(id),
    reported_against UUID REFERENCES users(id),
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
    severity VARCHAR(10) NOT NULL DEFAULT 'MEDIUM'
        CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    description TEXT NOT NULL,
    incident_latitude DECIMAL(10,8),
    incident_longitude DECIMAL(11,8),
    incident_address VARCHAR(500),
    evidence_url VARCHAR(500),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN'
        CHECK (status IN ('OPEN', 'UNDER_INVESTIGATION', 'RESOLVED', 'CLOSED')),
    assigned_to UUID REFERENCES users(id),
    resolution_notes TEXT,
    resolved_at TIMESTAMP,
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