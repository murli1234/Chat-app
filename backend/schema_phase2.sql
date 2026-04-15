-- ============================================================
-- AI Powered Secure Real-Time Chat Application
-- Schema Migration — Phase 2
-- MySQL 8.x
-- Run after schema.sql (Phase 1)
-- ============================================================

USE ai_chat_db;

-- ------------------------------------------------------------
-- Table: messages
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS messages (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    sender_id     BIGINT        NOT NULL,
    receiver_id   BIGINT        NOT NULL,
    content       TEXT          NOT NULL,
    message_type  VARCHAR(10)   NOT NULL DEFAULT 'TEXT',
    timestamp     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    delivered     TINYINT(1)    NOT NULL DEFAULT 0,
    `read`        TINYINT(1)    NOT NULL DEFAULT 0,

    CONSTRAINT pk_messages          PRIMARY KEY (id),
    CONSTRAINT fk_msg_sender        FOREIGN KEY (sender_id)   REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_msg_receiver      FOREIGN KEY (receiver_id) REFERENCES users(id) ON DELETE CASCADE,

    INDEX idx_msg_sender   (sender_id),
    INDEX idx_msg_receiver (receiver_id),
    INDEX idx_msg_timestamp(timestamp)

) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- Verify
-- ------------------------------------------------------------
-- DESCRIBE messages;
-- SELECT * FROM messages;
