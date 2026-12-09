-- Growth Path profile fields. Existing KYC and bootstrap accounts remain valid.
ALTER TABLE auth.users ADD COLUMN first_name VARCHAR(80);
ALTER TABLE auth.users ADD COLUMN last_name VARCHAR(80);
ALTER TABLE auth.users ADD COLUMN mobile_number VARCHAR(16);
