CREATE TABLE billing_settings
(
    group_id UUID PRIMARY KEY REFERENCES football_group (id),
    due_day  INTEGER NOT NULL,
    CONSTRAINT ck_billing_settings_due_day CHECK (due_day BETWEEN 1 AND 31)
);

CREATE TABLE charge
(
    id                UUID PRIMARY KEY,
    group_id          UUID           NOT NULL REFERENCES football_group (id),
    member_id         UUID           NOT NULL REFERENCES member (id),
    reference_month   DATE           NOT NULL,
    due_date          DATE           NOT NULL,
    paid_amount       NUMERIC(12, 2) NOT NULL DEFAULT 0,
    cancelled         BOOLEAN        NOT NULL DEFAULT FALSE,
    adjusts_charge_id UUID REFERENCES charge (id),
    created_at        TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT ck_charge_reference_month_first_day CHECK (EXTRACT(DAY FROM reference_month) = 1),
    CONSTRAINT ck_charge_paid_amount CHECK (paid_amount >= 0),
    CONSTRAINT ck_charge_not_self_adjustment CHECK (adjusts_charge_id IS NULL OR adjusts_charge_id <> id)
);

CREATE UNIQUE INDEX uq_charge_member_month
    ON charge (group_id, member_id, reference_month) WHERE adjusts_charge_id IS NULL;

CREATE INDEX ix_charge_group_month ON charge (group_id, reference_month);
CREATE INDEX ix_charge_member ON charge (member_id);
CREATE INDEX ix_charge_adjusts ON charge (adjusts_charge_id);

CREATE TABLE charge_line
(
    charge_id   UUID           NOT NULL REFERENCES charge (id),
    line_order  INTEGER        NOT NULL,
    kind        VARCHAR(12)    NOT NULL,
    description VARCHAR(120)   NOT NULL,
    source_id   UUID,
    amount      NUMERIC(12, 2) NOT NULL,
    PRIMARY KEY (charge_id, line_order),
    CONSTRAINT ck_charge_line_kind CHECK (kind IN ('MONTHLY_FEE', 'SURCHARGE', 'ADJUSTMENT')),
    CONSTRAINT ck_charge_line_amount CHECK (amount > 0)
);

CREATE TABLE member_month_setting
(
    id              UUID PRIMARY KEY,
    group_id        UUID        NOT NULL REFERENCES football_group (id),
    member_id       UUID        NOT NULL REFERENCES member (id),
    reference_month DATE        NOT NULL,
    treatment       VARCHAR(10) NOT NULL,
    due_day         INTEGER,
    billable_days   INTEGER,
    CONSTRAINT uq_member_month_setting UNIQUE (member_id, reference_month),
    CONSTRAINT ck_member_month_setting_first_day CHECK (EXTRACT(DAY FROM reference_month) = 1),
    CONSTRAINT ck_member_month_setting_treatment CHECK (treatment IN ('DEFAULT', 'PRORATED', 'FULL', 'EXEMPT')),
    CONSTRAINT ck_member_month_setting_due_day CHECK (due_day IS NULL OR due_day BETWEEN 1 AND 31),
    CONSTRAINT ck_member_month_setting_days CHECK (billable_days IS NULL OR billable_days BETWEEN 1 AND 31),
    CONSTRAINT ck_member_month_setting_days_prorated CHECK (billable_days IS NULL OR treatment = 'PRORATED')
);

CREATE INDEX ix_member_month_setting_group_month ON member_month_setting (group_id, reference_month);

COMMENT
ON COLUMN charge.reference_month IS 'Primeiro dia do mês de referência.';
COMMENT
ON COLUMN charge.adjusts_charge_id IS 'Preenchido nas cobranças de ajuste (diferença de reajuste); aponta para a cobrança original.';
COMMENT
ON INDEX uq_charge_member_month IS 'Garante uma cobrança-base por membro e mês (geração idempotente). Ajustes ficam fora da unicidade.';
