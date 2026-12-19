-- 1. Allow basic rider registration without a license number yet
ALTER TABLE rider_profiles
    ALTER COLUMN license_number DROP NOT NULL;

-- 2. Drop old verification_status check constraint FIRST and recreate with new statuses
DO $$
DECLARE
    cname text;
BEGIN
    SELECT conname INTO cname
    FROM pg_constraint
    WHERE conrelid = 'rider_profiles'::regclass
      AND contype = 'c'
      AND pg_get_constraintdef(oid) ILIKE '%verification_status%';
    IF cname IS NOT NULL THEN
        EXECUTE format('ALTER TABLE rider_profiles DROP CONSTRAINT %I', cname);
    END IF;
END $$;

ALTER TABLE rider_profiles
    ADD CONSTRAINT chk_rider_profiles_verification_status
    CHECK (verification_status IN ('BASIC_PENDING', 'ONBOARDING', 'PENDING', 'APPROVED', 'REJECTED', 'SUSPENDED'));

-- 3. Backfill any existing RIDER users who have no rider_profiles row (e.g. Lilian)
INSERT INTO rider_profiles (id, user_id, verification_status, is_online, average_rating, total_rides, created_at, updated_at)
SELECT gen_random_uuid(), u.id, 'BASIC_PENDING', false, 0.00, 0, NOW(), NOW()
FROM users u
LEFT JOIN rider_profiles rp ON rp.user_id = u.id
WHERE u.role = 'RIDER' AND rp.id IS NULL;