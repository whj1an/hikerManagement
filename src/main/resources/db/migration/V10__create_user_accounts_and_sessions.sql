-- SEG3102 Project. Haojian Wang, 300411829 (Member 1 part)
-- User accounts (one per hiker, plus administrators) and sign-in sessions.
-- Passwords are stored only as BCrypt hashes.

CREATE TABLE user_accounts (
    id                  UUID         PRIMARY KEY,
    login_email         VARCHAR(254) NOT NULL,
    hiker_id            UUID,
    roles               VARCHAR(100) NOT NULL,   -- comma separated: HIKER, ADMINISTRATOR
    password_hash       VARCHAR(100) NOT NULL,
    password_algorithm  VARCHAR(20)  NOT NULL,
    password_changed_at TIMESTAMPTZ  NOT NULL,
    enabled             BOOLEAN      NOT NULL,
    version             BIGINT       NOT NULL,
    CONSTRAINT uq_user_accounts_email UNIQUE (login_email),
    CONSTRAINT uq_user_accounts_hiker UNIQUE (hiker_id)
);

CREATE TABLE sessions (
    id          UUID        PRIMARY KEY,   -- also the bearer token sent by the browser
    account_id  UUID        NOT NULL,
    issued_at   TIMESTAMPTZ NOT NULL,
    expires_at  TIMESTAMPTZ NOT NULL,
    revoked_at  TIMESTAMPTZ,
    version     BIGINT      NOT NULL
);

CREATE INDEX ix_sessions_account ON sessions (account_id);
