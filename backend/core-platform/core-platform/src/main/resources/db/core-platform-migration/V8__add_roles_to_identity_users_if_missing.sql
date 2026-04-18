ALTER TABLE IF EXISTS identity_schema.users
    ADD COLUMN IF NOT EXISTS roles VARCHAR(255) NOT NULL DEFAULT 'USER';

UPDATE identity_schema.users
SET roles = 'USER'
WHERE roles IS NULL OR BTRIM(roles) = '';
