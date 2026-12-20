CREATE TABLE member
(
    id               UUID         NOT NULL,
    group_id         UUID         NOT NULL,
    full_name        VARCHAR(120) NOT NULL,
    phone            VARCHAR(11),
    playing_position VARCHAR(20)  NOT NULL,
    joined_on        DATE         NOT NULL,
    notes            VARCHAR(500),
    status           VARCHAR(20)  NOT NULL,
    linked_user_id   UUID,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_member PRIMARY KEY (id),
    CONSTRAINT fk_member_group FOREIGN KEY (group_id) REFERENCES football_group (id),
    CONSTRAINT fk_member_user FOREIGN KEY (linked_user_id) REFERENCES app_user (id) ON DELETE SET NULL,
    CONSTRAINT ck_member_position CHECK (playing_position IN ('GOALKEEPER', 'OUTFIELD')),
    CONSTRAINT ck_member_status CHECK (status IN ('ACTIVE', 'ON_LEAVE', 'INACTIVE')),
    CONSTRAINT ck_member_phone CHECK (phone IS NULL OR phone ~ '^[0-9]{10,11}$'
)
    );

CREATE UNIQUE INDEX uq_member_group_user ON member (group_id, linked_user_id) WHERE linked_user_id IS NOT NULL;
CREATE INDEX ix_member_group_status_name ON member (group_id, status, full_name);
