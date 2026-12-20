CREATE TABLE football_group
(
    id              UUID PRIMARY KEY,
    slug            VARCHAR(60)  NOT NULL,
    name            VARCHAR(120) NOT NULL,
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    logo_url        VARCHAR(500),
    primary_color   VARCHAR(7)   NOT NULL,
    secondary_color VARCHAR(7)   NOT NULL,
    accent_color    VARCHAR(7)   NOT NULL,
    founded_year    SMALLINT,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_football_group_slug UNIQUE (slug),
    CONSTRAINT ck_football_group_slug CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'
) ,
    CONSTRAINT ck_football_group_primary_color CHECK (primary_color ~ '^#[0-9A-Fa-f]{6}$'),
    CONSTRAINT ck_football_group_secondary_color CHECK (secondary_color ~ '^#[0-9A-Fa-f]{6}$'),
    CONSTRAINT ck_football_group_accent_color CHECK (accent_color ~ '^#[0-9A-Fa-f]{6}$')
);

COMMENT
ON TABLE football_group IS 'Grupo de futebol (tenant). Toda tabela de negócio referencia football_group.id.';
