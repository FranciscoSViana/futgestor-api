-- Cadastro de novo gestor com confirmação por e-mail. Nada vai para football_group nem app_user antes da confirmação.
-- Do token só se guarda o hash SHA-256; da senha, só o hash BCrypt; do IP, só o hash. Linhas vencidas são apagadas
-- pela rotina de manutenção (POST /api/v1/internal/signups/purge).
CREATE TABLE pending_signup
(
    id                UUID PRIMARY KEY,
    email             VARCHAR(254) NOT NULL,
    full_name         VARCHAR(120) NOT NULL,
    password_hash     VARCHAR(255) NOT NULL,
    group_name        VARCHAR(120) NOT NULL,
    token_hash        VARCHAR(64)  NOT NULL,
    terms_version     VARCHAR(20)  NOT NULL,
    terms_accepted_at TIMESTAMPTZ  NOT NULL,
    ip_hash           VARCHAR(64),
    created_at        TIMESTAMPTZ  NOT NULL,
    expires_at        TIMESTAMPTZ  NOT NULL,
    confirmed_at      TIMESTAMPTZ,
    CONSTRAINT uq_pending_signup_token_hash UNIQUE (token_hash),
    CONSTRAINT ck_pending_signup_token_hash_length CHECK (length(token_hash) = 64),
    CONSTRAINT ck_pending_signup_email_lower CHECK (email = lower(email)),
    CONSTRAINT ck_pending_signup_expiry CHECK (expires_at > created_at)
);

CREATE INDEX ix_pending_signup_email ON pending_signup (email);
CREATE INDEX ix_pending_signup_expires ON pending_signup (expires_at);

COMMENT ON COLUMN pending_signup.confirmed_at IS 'Preenchido quando o link foi usado; a conta e o grupo já existem.';
COMMENT ON COLUMN pending_signup.ip_hash IS 'SHA-256 do IP de origem, só para investigar abuso; o IP em si nunca é gravado.';
