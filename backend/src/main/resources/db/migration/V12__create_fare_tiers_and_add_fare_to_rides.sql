-- Distance-tiered pricing, admin-editable in future (fleet-owner customization).
-- fare = base_fare + (per_km_rate * distance_km), tier selected by distance band.
CREATE TABLE fare_tiers (
    id UUID PRIMARY KEY,
    min_distance_km NUMERIC(6,2) NOT NULL,
    max_distance_km NUMERIC(6,2),
    base_fare NUMERIC(8,2) NOT NULL,
    per_km_rate NUMERIC(8,2) NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Seed defaults -- editable later via admin portal, not hardcoded logic.
INSERT INTO fare_tiers (id, min_distance_km, max_distance_km, base_fare, per_km_rate, active) VALUES
    ('a1000000-0000-0000-0000-000000000001', 0.00, 3.00,  10.00, 1.50, true),
    ('a1000000-0000-0000-0000-000000000002', 3.01, 8.00,  15.00, 2.00, true),
    ('a1000000-0000-0000-0000-000000000003', 8.01, 15.00, 25.00, 2.50, true),
    ('a1000000-0000-0000-0000-000000000004', 15.01, NULL, 40.00, 3.00, true);

ALTER TABLE rides ADD COLUMN fare_amount NUMERIC(8,2);
ALTER TABLE rides ADD COLUMN distance_km NUMERIC(6,2);
