-- =============================================================================
-- V4__add_close_fields_to_sessions.sql
-- Add closed_at and close_reason columns to conversation_sessions
-- =============================================================================

ALTER TABLE conversation_sessions 
ADD COLUMN closed_at TIMESTAMPTZ,
ADD COLUMN close_reason VARCHAR(64);
