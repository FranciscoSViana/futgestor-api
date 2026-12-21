-- Novo tipo de lançamento: abate de crédito do membro numa cobrança.
-- Os gatilhos de imutabilidade só disparam em UPDATE/DELETE de linhas, então alterar constraints é seguro.
ALTER TABLE billing_ledger_entries DROP CONSTRAINT ck_ledger_kind;
ALTER TABLE billing_ledger_entries
    ADD CONSTRAINT ck_ledger_kind CHECK (kind IN ('PAYMENT', 'REVERSAL', 'CREDIT_APPLICATION'));

ALTER TABLE billing_ledger_entries DROP CONSTRAINT ck_ledger_reversal_link;
ALTER TABLE billing_ledger_entries
    ADD CONSTRAINT ck_ledger_reversal_link CHECK (
        (kind IN ('PAYMENT', 'CREDIT_APPLICATION') AND reverses_entry_id IS NULL)
            OR (kind = 'REVERSAL' AND reverses_entry_id IS NOT NULL));

ALTER TABLE billing_ledger_entries
    ADD CONSTRAINT ck_ledger_credit_application_charge CHECK (kind <> 'CREDIT_APPLICATION' OR charge_id IS NOT NULL);
