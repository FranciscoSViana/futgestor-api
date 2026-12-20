CREATE TABLE invitation
(
    id          UUID PRIMARY KEY,
    group_id    UUID         NOT NULL REFERENCES football_group (id),
    email       VARCHAR(254) NOT NULL,
    full_name   VARCHAR(120) NOT NULL,
    role        VARCHAR(10)  NOT NULL,
    token_hash  VARCHAR(64)  NOT NULL,
    invited_by  UUID REFERENCES app_user (id),
    created_at  TIMESTAMPTZ  NOT NULL,
    expires_at  TIMESTAMPTZ  NOT NULL,
    status      VARCHAR(10)  NOT NULL,
    accepted_at TIMESTAMPTZ,
    CONSTRAINT uq_invitation_token_hash UNIQUE (token_hash),
    CONSTRAINT ck_invitation_token_hash_length CHECK (length(token_hash) = 64),
    CONSTRAINT ck_invitation_email_lower CHECK (email = lower(email)),
    CONSTRAINT ck_invitation_role CHECK (role IN ('MANAGER', 'MEMBER')),
    CONSTRAINT ck_invitation_status CHECK (status IN ('PENDING', 'ACCEPTED', 'REVOKED')),
    CONSTRAINT ck_invitation_expiry CHECK (expires_at > created_at),
    CONSTRAINT ck_invitation_accepted CHECK ((status = 'ACCEPTED') = (accepted_at IS NOT NULL))
);

CREATE INDEX ix_invitation_group_email ON invitation (group_id, email);

COMMENT
ON COLUMN invitation.token_hash IS 'SHA-256 (hex) do token. O token em si nunca é gravado.';
COMMENT
ON COLUMN invitation.invited_by IS 'Nulo = convite de sistema (criação do primeiro gestor de um grupo).';
