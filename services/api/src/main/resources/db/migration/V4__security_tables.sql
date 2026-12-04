-- Rentigo security tables (Flyway migration V4)
-- Failed login attempt tracking for account lockout
-- Token blocklist for JWT revocation on logout

CREATE TABLE failed_login_attempts (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  email VARCHAR(255) NOT NULL,
  attempt_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  ip_address VARCHAR(45)
);

CREATE INDEX idx_failed_login_email ON failed_login_attempts(email, attempt_at DESC);

CREATE TABLE token_blocklist (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  jti VARCHAR(255) NOT NULL UNIQUE,
  expires_at TIMESTAMPTZ NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_token_blocklist_expires ON token_blocklist(expires_at);