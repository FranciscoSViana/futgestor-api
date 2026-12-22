CREATE TABLE billing_notification_settings
(
    group_id                   UUID PRIMARY KEY REFERENCES football_group (id),
    group_message_enabled      BOOLEAN      NOT NULL DEFAULT TRUE,
    individual_message_enabled BOOLEAN      NOT NULL DEFAULT FALSE,
    email_enabled              BOOLEAN      NOT NULL DEFAULT FALSE,
    sms_enabled                BOOLEAN      NOT NULL DEFAULT FALSE,
    reminder_offsets           VARCHAR(40)  NOT NULL DEFAULT '-3,0,5',
    group_template             VARCHAR(1000),
    individual_template        VARCHAR(1000),
    updated_at                 TIMESTAMPTZ  NOT NULL,
    updated_by                 VARCHAR(255) NOT NULL,
    CONSTRAINT ck_billing_notification_offsets CHECK (reminder_offsets ~ '^-?[0-9]+(,-?[0-9]+){0,5}$'
)
    );

COMMENT
ON TABLE billing_notification_settings IS 'Canais e regras de lembrete de cobrança de cada grupo';
COMMENT
ON COLUMN billing_notification_settings.reminder_offsets IS 'Dias em relação ao vencimento, separados por vírgula: negativo = antes, positivo = depois';
