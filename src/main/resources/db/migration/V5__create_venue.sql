CREATE TABLE venue
(
    id         UUID PRIMARY KEY,
    group_id   UUID        NOT NULL REFERENCES football_group (id),
    name       VARCHAR(80) NOT NULL,
    active     BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_venue_name_length CHECK (char_length(name) BETWEEN 2 AND 80)
);

CREATE INDEX ix_venue_group_name ON venue (group_id, name);

CREATE TABLE venue_rent
(
    venue_id       UUID           NOT NULL REFERENCES venue (id) ON DELETE CASCADE,
    effective_from DATE           NOT NULL,
    amount         NUMERIC(12, 2) NOT NULL,
    PRIMARY KEY (venue_id, effective_from),
    CONSTRAINT ck_venue_rent_first_day CHECK (EXTRACT(DAY FROM effective_from) = 1),
    CONSTRAINT ck_venue_rent_positive CHECK (amount >= 0)
);
