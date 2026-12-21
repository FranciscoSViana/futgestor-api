-- Saldo inicial: nova linha de cobrança (OPENING) e novo lançamento de crédito (OPENING_CREDIT).
ALTER TABLE charge_line DROP CONSTRAINT ck_charge_line_kind;
ALTER TABLE charge_line
    ADD CONSTRAINT ck_charge_line_kind CHECK (kind IN ('MONTHLY_FEE', 'SURCHARGE', 'ADJUSTMENT', 'OPENING'));

ALTER TABLE billing_ledger_entries DROP CONSTRAINT ck_ledger_kind;
ALTER TABLE billing_ledger_entries
    ADD CONSTRAINT ck_ledger_kind CHECK (kind IN ('PAYMENT', 'REVERSAL', 'CREDIT_APPLICATION', 'OPENING_CREDIT'));

ALTER TABLE billing_ledger_entries DROP CONSTRAINT ck_ledger_reversal_link;
ALTER TABLE billing_ledger_entries
    ADD CONSTRAINT ck_ledger_reversal_link CHECK (
        (kind IN ('PAYMENT', 'CREDIT_APPLICATION', 'OPENING_CREDIT') AND reverses_entry_id IS NULL)
            OR (kind = 'REVERSAL' AND reverses_entry_id IS NOT NULL));

ALTER TABLE billing_ledger_entries
    ADD CONSTRAINT ck_ledger_opening_credit_no_charge CHECK (kind <> 'OPENING_CREDIT' OR charge_id IS NULL);
