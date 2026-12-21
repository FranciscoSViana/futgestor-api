CREATE TABLE billing_ledger_entries
(
    id                UUID PRIMARY KEY,
    group_id          UUID           NOT NULL REFERENCES football_group (id),
    member_id         UUID           NOT NULL,
    charge_id         UUID REFERENCES charge (id),
    kind              VARCHAR(20)    NOT NULL,
    amount            NUMERIC(12, 2) NOT NULL,
    occurred_on       DATE           NOT NULL,
    method            VARCHAR(20)    NOT NULL,
    note              VARCHAR(200),
    reverses_entry_id UUID REFERENCES billing_ledger_entries (id),
    recorded_by       VARCHAR(255)   NOT NULL,
    recorded_at       TIMESTAMPTZ    NOT NULL,
    CONSTRAINT ck_ledger_amount_positive CHECK (amount > 0),
    CONSTRAINT ck_ledger_kind CHECK (kind IN ('PAYMENT', 'REVERSAL')),
    CONSTRAINT ck_ledger_method CHECK (method IN ('PIX', 'CASH', 'TRANSFER', 'OTHER')),
    CONSTRAINT ck_ledger_reversal_link CHECK (
        (kind = 'PAYMENT' AND reverses_entry_id IS NULL)
            OR (kind = 'REVERSAL' AND reverses_entry_id IS NOT NULL))
);

CREATE UNIQUE INDEX uq_ledger_one_reversal_per_entry
    ON billing_ledger_entries (reverses_entry_id) WHERE reverses_entry_id IS NOT NULL;
CREATE INDEX ix_ledger_group_member ON billing_ledger_entries (group_id, member_id, occurred_on);
CREATE INDEX ix_ledger_charge ON billing_ledger_entries (charge_id) WHERE charge_id IS NOT NULL;

CREATE FUNCTION billing_ledger_entries_immutable() RETURNS trigger AS $$
BEGIN
    RAISE
EXCEPTION 'billing_ledger_entries é imutável: use lançamento compensatório';
END;
$$
LANGUAGE plpgsql;

CREATE TRIGGER trg_billing_ledger_entries_immutable
    BEFORE UPDATE OR
DELETE
ON billing_ledger_entries
    FOR EACH ROW EXECUTE FUNCTION billing_ledger_entries_immutable();
