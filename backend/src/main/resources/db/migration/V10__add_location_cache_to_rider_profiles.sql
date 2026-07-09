-- Denormalized "last known position" cache for fast nearby-rider search.
-- location_history remains the append-only audit trail (every ping, forever);
-- these three columns are overwritten on every location update so that
-- "find nearby riders" never has to scan location_history at request time.
ALTER TABLE rider_profiles
    ADD COLUMN last_known_latitude DECIMAL(10,8),
    ADD COLUMN last_known_longitude DECIMAL(11,8),
    ADD COLUMN last_location_updated_at TIMESTAMP;

CREATE INDEX idx_rider_profiles_last_location
    ON rider_profiles (last_known_latitude, last_known_longitude)
    WHERE is_online = true;
