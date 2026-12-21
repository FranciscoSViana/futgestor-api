-- Estado atual do fechamento de cada mes de cobranca (ausencia de linha = mes aberto).
CREATE TABLE billing_month_closure
(
    id              UUID PRIMARY KEY,
    group_id        UUID         NOT NULL,
    reference_month VARCHAR(7)   NOT NULL,
    status          VARCHAR(10)  NOT NULL,
    changed_at      TIMESTAMPTZ  NOT NULL,
    changed_by      VARCHAR(255) NOT NULL,
    reason          VARCHAR(200),
    CONSTRAINT uq_month_closure UNIQUE (group_id, reference_month),
    CONSTRAINT ck_month_closure_status CHECK (status IN ('OPEN', 'CLOSED')),
    CONSTRAINT ck_month_closure_month CHECK (reference_month ~ '^[0-9]{4}-(0[1-9]|1[0-2])$'
)
    );

-- Historico imutavel de fechamentos e reaberturas.
CREATE TABLE billing_month_closure_events
(
    id              UUID PRIMARY KEY,
    group_id        UUID         NOT NULL,
    reference_month VARCHAR(7)   NOT NULL,
    action          VARCHAR(10)  NOT NULL,
    reason          VARCHAR(200),
    performed_by    VARCHAR(255) NOT NULL,
    performed_at    TIMESTAMPTZ  NOT NULL,
    CONSTRAINT ck_month_event_action CHECK (action IN ('CLOSE', 'REOPEN')
) ,
    CONSTRAINT ck_month_event_month CHECK (reference_month ~ '^[0-9]{4}-(0[1-9]|1[0-2])$'),
    CONSTRAINT ck_month_event_reopen_reason
        CHECK (action <> 'REOPEN' OR (reason IS NOT NULL AND length(btrim(reason)) >= 5))
);

CREATE INDEX ix_month_closure_events_group ON billing_month_closure_events (group_id, performed_at);

CREATE FUNCTION billing_month_closure_events_immutable() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
    RAISE
EXCEPTION 'billing_month_closure_events e imutavel (%)', TG_OP
        USING ERRCODE = 'restrict_violation';
END;
$$;

CREATE TRIGGER trg_month_closure_events_immutable
    BEFORE UPDATE OR
DELETE
ON billing_month_closure_events
    FOR EACH ROW EXECUTE FUNCTION billing_month_closure_events_immutable();
