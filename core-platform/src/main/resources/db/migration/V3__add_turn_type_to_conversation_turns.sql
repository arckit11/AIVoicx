-- V3__add_turn_type_to_conversation_turns.sql

-- Add turn_type to conversation_turns to differentiate standard messages from system structural summaries.
ALTER TABLE conversation_turns ADD COLUMN IF NOT EXISTS turn_type VARCHAR(32) NOT NULL DEFAULT 'message';
ALTER TABLE conversation_turns ALTER COLUMN turn_type DROP DEFAULT;
