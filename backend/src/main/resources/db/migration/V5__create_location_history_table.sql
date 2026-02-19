CREATE TABLE location_history (
    id BIGSERIAL PRIMARY KEY,
    rider_id BIGINT NOT NULL REFERENCES users(id),
    ride_id BIGINT REFERENCES rides(id),
    latitude DECIMAL(10,8) NOT NULL,
    longitude DECIMAL(11,8) NOT NULL,
    accuracy DECIMAL(6,2),
    recorded_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_location_history_rider_id ON location_history(rider_id);
CREATE INDEX idx_location_history_ride_id ON location_history(ride_id);
CREATE INDEX idx_location_history_recorded_at ON location_history(recorded_at);
