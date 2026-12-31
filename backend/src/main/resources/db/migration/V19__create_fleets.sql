ALTER TABLE users DROP CONSTRAINT IF EXISTS users_role_check;
ALTER TABLE users ADD CONSTRAINT users_role_check
    CHECK (role IN ('CUSTOMER', 'RIDER', 'ADMIN', 'FLEET_OWNER'));

CREATE TABLE fleet_members (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id UUID NOT NULL REFERENCES users(id),
    rider_id UUID NOT NULL REFERENCES users(id),
    status VARCHAR(10) NOT NULL DEFAULT 'INVITED' CHECK (status IN ('INVITED', 'ACTIVE')),
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (owner_id, rider_id)
);
-- a rider belongs to at most one fleet at a time
CREATE UNIQUE INDEX uq_fleet_active_rider ON fleet_members(rider_id) WHERE status = 'ACTIVE';

CREATE TABLE fleet_vehicles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id UUID NOT NULL REFERENCES users(id),
    plate_number VARCHAR(20) NOT NULL UNIQUE,
    make VARCHAR(100) NOT NULL,
    model VARCHAR(100) NOT NULL,
    assigned_rider_id UUID UNIQUE REFERENCES users(id),
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

-- record keeping only: SafeRide never holds or moves this money
CREATE TABLE fleet_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id UUID NOT NULL REFERENCES users(id),
    rider_id UUID REFERENCES users(id),
    type VARCHAR(10) NOT NULL CHECK (type IN ('REMITTANCE', 'EXPENSE')),
    amount NUMERIC(12,2) NOT NULL CHECK (amount > 0),
    note VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
