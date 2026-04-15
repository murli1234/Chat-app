-- ============================================================
-- AI Powered Secure Real-Time Chat Application
-- Schema Migration — Phase 3
-- MySQL 8.x
-- Run after schema_phase2.sql
-- ============================================================

USE ai_chat_db;

-- Add deliveredAt timestamp (nullable — set when delivered flips to true)
ALTER TABLE messages
    ADD COLUMN IF NOT EXISTS delivered_at DATETIME NULL DEFAULT NULL
        AFTER delivered;

-- Add readAt timestamp (nullable — set when read flips to true)
ALTER TABLE messages
    ADD COLUMN IF NOT EXISTS read_at DATETIME NULL DEFAULT NULL
        AFTER `read`;

-- Backfill deliveredAt for rows already marked delivered (Phase 2 data)
UPDATE messages
SET delivered_at = timestamp
WHERE delivered = 1
  AND delivered_at IS NULL;

-- ------------------------------------------------------------
-- Verify
-- ------------------------------------------------------------
-- DESCRIBE messages;
-- SELECT id, delivered, delivered_at, `read`, read_at FROM messages LIMIT 10;
