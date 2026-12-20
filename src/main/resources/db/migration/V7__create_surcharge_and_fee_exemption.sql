CREATE TABLE surcharge
(
    id            UUID PRIMARY KEY,
    group_id      UUID        NOT NULL REFERENCES football_group (id),
    name          VARCHAR(60) NOT NULL,
    recurring     BOOLEAN     NOT NULL,
    first_month   DATE        NOT NULL,
    inactive_from DATE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_surcharge_name_length CHECK (char_length(name) BETWEEN 2 AND 60),
    CONSTRAINT ck_surcharge_first_month_day CHECK (EXTRACT(DAY FROM first_month) = 1),
    CONSTRAINT ck_surcharge_inactive_from_day CHECK (inactive_from IS NULL OR EXTRACT(DAY FROM inactive_from) = 1)
);

CREATE INDEX ix_surcharge_group_first_month ON surcharge (group_id, first_month, name);

CREATE TABLE surcharge_price
(
    surcharge_id   UUID           NOT NULL REFERENCES surcharge (id) ON DELETE CASCADE,
    effective_from DATE           NOT NULL,
    amount         NUMERIC(12, 2) NOT NULL,
    PRIMARY KEY (surcharge_id, effective_from),
    CONSTRAINT ck_surcharge_price_first_day CHECK (EXTRACT(DAY FROM effective_from) = 1),
    CONSTRAINT ck_surcharge_price_positive CHECK (amount > 0)
);

CREATE TABLE surcharge_exempt_member
(
    surcharge_id UUID NOT NULL REFERENCES surcharge (id) ON DELETE CASCADE,
    member_id    UUID NOT NULL,
    PRIMARY KEY (surcharge_id, member_id)
);

CREATE TABLE member_fee_exemption
(
    id          UUID PRIMARY KEY,
    group_id    UUID        NOT NULL REFERENCES football_group (id),
    member_id   UUID        NOT NULL,
    from_month  DATE        NOT NULL,
    until_month DATE,
    reason      VARCHAR(200),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_member_fee_exemption_from_day CHECK (EXTRACT(DAY FROM from_month) = 1),
    CONSTRAINT ck_member_fee_exemption_until_day CHECK (until_month IS NULL OR EXTRACT(DAY FROM until_month) = 1),
    CONSTRAINT ck_member_fee_exemption_window CHECK (until_month IS NULL OR until_month >= from_month)
);

CREATE INDEX ix_member_fee_exemption_group_member ON member_fee_exemption (group_id, member_id);
