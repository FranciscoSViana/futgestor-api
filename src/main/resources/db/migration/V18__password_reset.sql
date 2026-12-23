-- Links de redefinição de senha. Do token só se guarda o hash SHA-256 (hex); o token em si nunca é gravado.
CREATE TABLE password_reset_token
(
    id           UUID PRIMARY KEY,
    user_id      UUID        NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    token_hash   VARCHAR(64) NOT NULL,
    channel      VARCHAR(20) NOT NULL,
    requested_by UUID REFERENCES app_user (id) ON DELETE SET NULL,
    created_at   TIMESTAMPTZ NOT NULL,
    expires_at   TIMESTAMPTZ NOT NULL,
    used_at      TIMESTAMPTZ,
    CONSTRAINT uq_password_reset_token_hash UNIQUE (token_hash),
    CONSTRAINT ck_password_reset_token_hash_length CHECK (length(token_hash) = 64),
    CONSTRAINT ck_password_reset_channel CHECK (channel IN ('MANUAL', 'EMAIL', 'WHATSAPP', 'TELEGRAM')),
    CONSTRAINT ck_password_reset_expiry CHECK (expires_at > created_at)
);

CREATE INDEX ix_password_reset_user ON password_reset_token (user_id);

COMMENT ON COLUMN password_reset_token.requested_by IS 'Nulo = pedido feito pela própria pessoa (esqueci minha senha).';
COMMENT ON COLUMN password_reset_token.used_at IS 'Preenchido quando o link foi usado ou invalidado por um pedido mais novo.';
