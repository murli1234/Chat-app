-- ============================================================
-- AI Powered Secure Real-Time Chat Application
-- Schema Migration — Phase 4
-- MySQL 8.x
-- Run after schema_phase3.sql
-- ============================================================

USE ai_chat_db;

-- Allow content to be NULL (media-only messages have no text)
ALTER TABLE messages
    MODIFY COLUMN content TEXT NULL;

-- Public URL of the uploaded file (nullable — text-only messages leave this null)
ALTER TABLE messages
    ADD COLUMN IF NOT EXISTS media_url VARCHAR(512) NULL DEFAULT NULL
        AFTER read_at;

-- Media type: IMAGE or FILE (nullable — only set when media_url is present)
ALTER TABLE messages
    ADD COLUMN IF NOT EXISTS media_type VARCHAR(10) NULL DEFAULT NULL
        AFTER media_url;

-- Index for querying media messages efficiently
CREATE INDEX IF NOT EXISTS idx_msg_media_type ON messages (media_type);

-- ------------------------------------------------------------
-- Verify
-- ------------------------------------------------------------
-- DESCRIBE messages;
-- SELECT id, content, media_url, media_type FROM messages LIMIT 10;
