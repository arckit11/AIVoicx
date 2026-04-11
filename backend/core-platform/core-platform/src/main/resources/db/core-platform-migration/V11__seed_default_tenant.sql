-- =============================================================================
-- Seed default tenant to support local development flows
-- =============================================================================

INSERT INTO tenants (id, name, slug, plan, active, created_at, updated_at)
VALUES (
    '00000000-0000-0000-0000-000000000000',
    'Default Tenant',
    'default',
    'free',
    TRUE,
    now(),
    now()
)
ON CONFLICT (id) DO NOTHING;
