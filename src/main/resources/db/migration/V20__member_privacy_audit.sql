-- Trilha de privacidade (LGPD): quem exportou os dados de um membro ou o anonimizou, e quando.
-- Guarda só ids, ação, quem fez e quando; nunca o conteúdo dos dados. Imutável como o ledger.
-- Sem FK de propósito: o registro precisa sobreviver a qualquer mudança no cadastro.
CREATE TABLE member_privacy_audit
(
    id           UUID PRIMARY KEY,
    group_id     UUID         NOT NULL,
    member_id    UUID         NOT NULL,
    action       VARCHAR(20)  NOT NULL,
    performed_by VARCHAR(255) NOT NULL,
    performed_at TIMESTAMPTZ  NOT NULL,
    CONSTRAINT ck_member_privacy_audit_action CHECK (action IN ('EXPORT', 'ANONYMIZE'))
);

CREATE INDEX ix_member_privacy_audit_group ON member_privacy_audit (group_id, performed_at DESC);

CREATE FUNCTION member_privacy_audit_immutable() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'member_privacy_audit e imutavel (%)', TG_OP
        USING ERRCODE = 'restrict_violation';
END;
$$;

CREATE TRIGGER trg_member_privacy_audit_immutable
    BEFORE UPDATE OR DELETE
    ON member_privacy_audit
    FOR EACH ROW EXECUTE FUNCTION member_privacy_audit_immutable();

COMMENT ON TABLE member_privacy_audit IS 'Exportações e anonimizações de dados de membros (LGPD). Sem conteúdo pessoal.';
