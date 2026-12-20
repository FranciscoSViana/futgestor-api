CREATE TABLE app_user
(
    id            UUID PRIMARY KEY,
    email         VARCHAR(254) NOT NULL,
    full_name     VARCHAR(120) NOT NULL,
    status        VARCHAR(10)  NOT NULL,
    password_hash VARCHAR(255),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_app_user_email UNIQUE (email),
    CONSTRAINT ck_app_user_email_lower CHECK (email = lower(email)),
    CONSTRAINT ck_app_user_status CHECK (status IN ('PENDING', 'ACTIVE', 'DISABLED')),
    CONSTRAINT ck_app_user_password CHECK (
        (status = 'PENDING' AND password_hash IS NULL)
            OR (status = 'ACTIVE' AND password_hash IS NOT NULL)
            OR status = 'DISABLED')
);

CREATE TABLE group_membership
(
    id         UUID PRIMARY KEY,
    user_id    UUID        NOT NULL REFERENCES app_user (id),
    group_id   UUID        NOT NULL REFERENCES football_group (id),
    role       VARCHAR(10) NOT NULL,
    active     BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_group_membership UNIQUE (user_id, group_id),
    CONSTRAINT ck_group_membership_role CHECK (role IN ('MANAGER', 'MEMBER'))
);

CREATE INDEX ix_group_membership_group ON group_membership (group_id);
