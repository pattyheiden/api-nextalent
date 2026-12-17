CREATE TABLE meetings (
    id VARCHAR(64) NOT NULL PRIMARY KEY,
    code VARCHAR(32) NOT NULL,
    title VARCHAR(100) NOT NULL,
    notes VARCHAR(1000) NOT NULL,
    starts_at TIMESTAMP WITH TIME ZONE NOT NULL,
    ends_at TIMESTAMP WITH TIME ZONE NOT NULL,
    status VARCHAR(20) NOT NULL,
    host_id VARCHAR(64) NOT NULL,
    participant_id VARCHAR(64),
    vacancy_id VARCHAR(64),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT DEFAULT 0 NOT NULL,
    CONSTRAINT uq_meetings_code UNIQUE (code),
    CONSTRAINT ck_meetings_period CHECK (ends_at > starts_at)
);

CREATE INDEX ix_meetings_period ON meetings (starts_at, ends_at);

CREATE TABLE meeting_attendees (
    meeting_id VARCHAR(64) NOT NULL,
    user_id VARCHAR(64) NOT NULL,
    PRIMARY KEY (meeting_id, user_id),
    CONSTRAINT fk_meeting_attendees_meeting FOREIGN KEY (meeting_id) REFERENCES meetings (id)
);

CREATE TABLE meeting_lock (
    id INTEGER NOT NULL PRIMARY KEY
);

INSERT INTO meeting_lock (id) VALUES (1);

INSERT INTO user_permissions (user_id, permission)
SELECT id, 'AGENDA_ACCESS'
FROM users
WHERE role IN ('LEADER', 'INCUBATOR');
