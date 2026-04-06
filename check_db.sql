-- Check if flyway_schema_history exists
SELECT EXISTS (
    SELECT 1 FROM information_schema.tables 
    WHERE table_schema='public' 
    AND table_name='flyway_schema_history'
) as flyway_table_exists;

-- List all tables in public schema
\echo '\n--- Tables in public schema ---'
SELECT tablename FROM pg_tables WHERE schemaname='public' ORDER BY tablename;

-- Check flyway history if it exists
\echo '\n--- Flyway migration history ---'
SELECT version, description, type, installed_on, success 
FROM flyway_schema_history 
ORDER BY installed_rank;

-- List all schemas
\echo '\n--- All schemas ---'
SELECT schemaname FROM information_schema.schemata 
WHERE schemaname NOT IN ('pg_catalog', 'information_schema') 
ORDER BY schemaname;
