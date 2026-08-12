-- =============================================================================
-- V6__password_reset_tokens.sql - Codes de reinitialisation de mot de passe
-- (OTP a 8 chiffres, courte duree de vie - voir AuthServiceImpl).
-- =============================================================================

CREATE TABLE password_reset_tokens (
    id               VARCHAR(36) PRIMARY KEY,
    user_id          VARCHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash       VARCHAR(255) NOT NULL,
    expires_at       TIMESTAMP NOT NULL,
    used             BOOLEAN NOT NULL DEFAULT FALSE,
    attempts_failed  INTEGER NOT NULL DEFAULT 0,
    created_at       TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX idx_password_reset_user ON password_reset_tokens(user_id);
