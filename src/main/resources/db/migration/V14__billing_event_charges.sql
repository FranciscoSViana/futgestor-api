-- Cobrança de evento: liga a cobrança ao evento, libera mais de uma cobrança por membro e mês
-- (mensalidade + evento) e impede cobrar o mesmo evento duas vezes do mesmo membro.
ALTER TABLE charge
    ADD COLUMN event_id UUID REFERENCES group_event (id);

DROP INDEX uq_charge_member_month;
CREATE UNIQUE INDEX uq_charge_member_month
    ON charge (group_id, member_id, reference_month) WHERE adjusts_charge_id IS NULL AND event_id IS NULL;

CREATE UNIQUE INDEX uq_charge_event_member
    ON charge (event_id, member_id) WHERE event_id IS NOT NULL AND cancelled = FALSE;

CREATE INDEX ix_charge_event ON charge (event_id) WHERE event_id IS NOT NULL;

ALTER TABLE charge
    ADD CONSTRAINT ck_charge_event_not_adjustment CHECK (event_id IS NULL OR adjusts_charge_id IS NULL);

ALTER TABLE charge_line DROP CONSTRAINT ck_charge_line_kind;
ALTER TABLE charge_line
    ADD CONSTRAINT ck_charge_line_kind CHECK (kind IN ('MONTHLY_FEE', 'SURCHARGE', 'ADJUSTMENT', 'OPENING', 'EVENT'));

COMMENT
ON COLUMN charge.event_id IS 'Preenchido nas cobranças de rateio de evento; aponta para o evento.';
COMMENT
ON INDEX uq_charge_member_month IS 'Garante uma cobrança-base mensal por membro e mês. Ajustes e cobranças de evento ficam fora.';
COMMENT
ON INDEX uq_charge_event_member IS 'Uma cobrança ativa por evento e membro. Cancelada, libera nova geração.';
