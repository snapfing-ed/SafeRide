ALTER TABLE users ADD COLUMN first_name VARCHAR(50);
ALTER TABLE users ADD COLUMN last_name  VARCHAR(50);

-- Copy existing full_name data into first_name and last_name (best effort)
UPDATE users SET 
  first_name = SPLIT_PART(full_name, ' ', 1),
  last_name  = CASE WHEN SPLIT_PART(full_name, ' ', 2) = '' THEN '' 
                    ELSE SUBSTRING(full_name FROM POSITION(' ' IN full_name) + 1) 
               END;

ALTER TABLE users ALTER COLUMN first_name SET NOT NULL;
ALTER TABLE users ALTER COLUMN last_name  SET NOT NULL;

ALTER TABLE users DROP COLUMN full_name;
