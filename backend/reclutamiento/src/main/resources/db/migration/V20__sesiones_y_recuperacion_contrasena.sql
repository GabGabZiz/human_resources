CREATE TABLE auth_session (
    id_auth_session BIGSERIAL PRIMARY KEY,
    id_user BIGINT NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMPTZ NOT NULL,
    last_used_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    revoked_at TIMESTAMPTZ,
    CONSTRAINT fk_auth_session_user FOREIGN KEY (id_user) REFERENCES app_user(id_user) ON DELETE CASCADE,
    CONSTRAINT uq_auth_session_token_hash UNIQUE (token_hash)
);

CREATE INDEX ix_auth_session_user ON auth_session(id_user);
CREATE INDEX ix_auth_session_expires ON auth_session(expires_at);

CREATE TABLE password_reset_token (
    id_password_reset_token BIGSERIAL PRIMARY KEY,
    id_user BIGINT NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at TIMESTAMPTZ,
    CONSTRAINT fk_password_reset_user FOREIGN KEY (id_user) REFERENCES app_user(id_user) ON DELETE CASCADE,
    CONSTRAINT uq_password_reset_token_hash UNIQUE (token_hash)
);

CREATE INDEX ix_password_reset_user ON password_reset_token(id_user);
CREATE INDEX ix_password_reset_expires ON password_reset_token(expires_at);
