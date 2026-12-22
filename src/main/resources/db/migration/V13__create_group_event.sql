CREATE TABLE group_event
(
    id         UUID PRIMARY KEY,
    group_id   UUID           NOT NULL REFERENCES football_group (id),
    event_type VARCHAR(12)    NOT NULL,
    title      VARCHAR(80)    NOT NULL,
    event_date DATE           NOT NULL,
    location   VARCHAR(120),
    notes      VARCHAR(500),
    total_cost NUMERIC(12, 2) NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT ck_group_event_type CHECK (event_type IN ('BARBECUE', 'MATCH', 'SOCIAL', 'OTHER')),
    CONSTRAINT ck_group_event_title CHECK (char_length(btrim(title)) >= 2),
    CONSTRAINT ck_group_event_cost CHECK (total_cost >= 0)
);

CREATE INDEX ix_group_event_group_date ON group_event (group_id, event_date DESC);

CREATE TABLE group_event_participant
(
    event_id  UUID          NOT NULL REFERENCES group_event (id) ON DELETE CASCADE,
    member_id UUID          NOT NULL REFERENCES member (id),
    weight    NUMERIC(5, 2) NOT NULL,
    PRIMARY KEY (event_id, member_id),
    CONSTRAINT ck_group_event_participant_weight CHECK (weight >= 0 AND weight <= 10)
);

CREATE INDEX ix_group_event_participant_member ON group_event_participant (member_id);
