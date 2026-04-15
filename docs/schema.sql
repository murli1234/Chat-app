-- ============================================================
-- AI Powered Secure Real-Time Chat App
-- Database Schema — Phase 1
-- MySQL 8.x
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
    password    VARCHAR(255)    NOT NULL,               -- BCrypt hash
    status      ENUM('ONLINE','OFFLINE')
                                NOT NULL DEFAULT 'OFFLINE',
    created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_users         PRIMARY KEY (id),
    CONSTRAINT uq_users_email   UNIQUE      (email),
    INDEX       idx_users_email             (email)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- Verify
-- ------------------------------------------------------------
-- SELECT * FROM users;
