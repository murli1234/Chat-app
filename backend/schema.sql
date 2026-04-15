-- ============================================================
-- AI Powered Secure Real-Time Chat Application
-- Database Schema — Phase 1
-- Compatible with: MySQL 8.x
-- ============================================================

CREATE DATABASE IF NOT EXISTS ai_chat_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE ai_chat_db;

-- ------------------------------------------------------------
-- Table: users
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id          BIGINT          NOT NULL AUTO_INCREMENT,
    name        VARCHAR(100)    NOT NULL,
    email       VARCHAR(150)    NOT NULL,
    password    VARCHAR(255)    NOT NULL,           -- stored as BCrypt hash
    status      VARCHAR(10)     NOT NULL DEFAULT 'OFFLINE',  -- ONLINE | OFFLINE
    created_at  TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_users       PRIMARY KEY (id),
    CONSTRAINT uq_users_email UNIQUE      (email),
    INDEX       idx_email                 (email)

) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- Quick verify (uncomment to run manually)
-- ------------------------------------------------------------
-- DESCRIBE users;
-- SELECT * FROM users;
