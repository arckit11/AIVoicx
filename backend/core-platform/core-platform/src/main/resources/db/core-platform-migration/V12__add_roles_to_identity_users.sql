-- =============================================================================
-- Add missing roles column to identity_schema.users
-- =============================================================================

ALTER TABLE identity_schema.users
    ADD COLUMN IF NOT EXISTS roles varchar;
