-- Autorização de cada membro para ser cobrado pelo WhatsApp (LGPD). Sem linha = não autorizou.
-- Fica em tabela própria para não mexer no cadastro de membros; apagar o membro apaga a autorização.
CREATE TABLE member_collection_consent
(
    member_id  UUID PRIMARY KEY REFERENCES member (id) ON DELETE CASCADE,
    group_id   UUID        NOT NULL,
    whatsapp   BOOLEAN     NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX ix_member_collection_consent_group ON member_collection_consent (group_id);

COMMENT ON TABLE member_collection_consent IS 'Consentimento de contato para cobrança. O padrão é não autorizado.';
