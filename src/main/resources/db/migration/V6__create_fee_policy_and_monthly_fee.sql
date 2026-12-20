CREATE TABLE fee_policy
(
    group_id          UUID PRIMARY KEY REFERENCES football_group (id),
    goalkeeper_exempt BOOLEAN     NOT NULL,
    on_leave_charged  BOOLEAN     NOT NULL,
    mid_month_entry   VARCHAR(10) NOT NULL,
    CONSTRAINT ck_fee_policy_mid_month CHECK (mid_month_entry IN ('PRORATED', 'FULL'))
);

CREATE TABLE monthly_fee_plan
(
    group_id UUID PRIMARY KEY REFERENCES football_group (id)
);

CREATE TABLE monthly_fee_price
(
    group_id       UUID           NOT NULL REFERENCES monthly_fee_plan (group_id) ON DELETE CASCADE,
    effective_from DATE           NOT NULL,
    amount         NUMERIC(12, 2) NOT NULL,
    PRIMARY KEY (group_id, effective_from),
    CONSTRAINT ck_monthly_fee_price_first_day CHECK (EXTRACT(DAY FROM effective_from) = 1),
    CONSTRAINT ck_monthly_fee_price_positive CHECK (amount > 0)
);
