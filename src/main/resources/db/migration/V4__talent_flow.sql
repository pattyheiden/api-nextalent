CREATE TABLE reservation_evaluations
(
    reservation_id   VARCHAR(64) PRIMARY KEY REFERENCES reservations (id),
    notes            VARCHAR(4000) NOT NULL,
    communication    INTEGER       NOT NULL CHECK (communication BETWEEN 1 AND 5),
    technical        INTEGER       NOT NULL CHECK (technical BETWEEN 1 AND 5),
    experience       INTEGER       NOT NULL CHECK (experience BETWEEN 1 AND 5),
    culture_fit      INTEGER       NOT NULL CHECK (culture_fit BETWEEN 1 AND 5),
    motivation       INTEGER       NOT NULL CHECK (motivation BETWEEN 1 AND 5),
    interest_percent INTEGER       NOT NULL,
    author_name      VARCHAR(100)  NOT NULL,
    author_job_title VARCHAR(80)   NOT NULL,
    updated_at       TIMESTAMPTZ   NOT NULL
);

CREATE TABLE recommendations
(
    id               VARCHAR(64) PRIMARY KEY,
    participant_id   VARCHAR(64)   NOT NULL REFERENCES participants (id),
    vacancy_id       VARCHAR(64)   NOT NULL REFERENCES vacancies (id),
    reason           VARCHAR(1000) NOT NULL,
    author_id        VARCHAR(64)   NOT NULL,
    author_name      VARCHAR(100)  NOT NULL,
    author_job_title VARCHAR(80)   NOT NULL,
    created_at       TIMESTAMPTZ   NOT NULL,
    CONSTRAINT uq_recommendation_pair UNIQUE (participant_id, vacancy_id)
);

CREATE TABLE waitlist_entries
(
    id                VARCHAR(64) PRIMARY KEY,
    sequence          BIGINT GENERATED ALWAYS AS IDENTITY,
    participant_id    VARCHAR(64)  NOT NULL REFERENCES participants (id),
    vacancy_id        VARCHAR(64)  NOT NULL REFERENCES vacancies (id),
    status            VARCHAR(20)  NOT NULL DEFAULT 'WAITING',
    requested_by_id   VARCHAR(64)  NOT NULL,
    requested_by_name VARCHAR(100) NOT NULL,
    created_at        TIMESTAMPTZ  NOT NULL,
    expires_at        TIMESTAMPTZ,
    CONSTRAINT ck_waitlist_expiration CHECK ((status = 'READY') = (expires_at IS NOT NULL))
);
CREATE UNIQUE INDEX uq_active_waitlist_pair ON waitlist_entries (participant_id, vacancy_id)
    WHERE status IN ('WAITING', 'READY');

CREATE TABLE follow_ups
(
    reservation_id VARCHAR(64) PRIMARY KEY REFERENCES reservations (id),
    hired_date     DATE        NOT NULL,
    start_date     DATE        NOT NULL,
    status         VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS'
);
INSERT INTO follow_ups(reservation_id, hired_date, start_date)
SELECT id, (updated_at AT TIME ZONE 'America/Sao_Paulo')::date, (updated_at AT TIME ZONE 'America/Sao_Paulo')::date
FROM reservations
WHERE status = 'HIRED';

CREATE TABLE follow_up_reviews
(
    reservation_id VARCHAR(64)   NOT NULL REFERENCES follow_ups (reservation_id),
    day            INTEGER       NOT NULL CHECK (day IN (30, 60, 90)),
    adaptation     INTEGER       NOT NULL CHECK (adaptation BETWEEN 1 AND 5),
    delivery       INTEGER       NOT NULL CHECK (delivery BETWEEN 1 AND 5),
    learning       INTEGER       NOT NULL CHECK (learning BETWEEN 1 AND 5),
    autonomy       INTEGER       NOT NULL CHECK (autonomy BETWEEN 1 AND 5),
    engagement     INTEGER       NOT NULL CHECK (engagement BETWEEN 1 AND 5),
    percent        INTEGER       NOT NULL,
    notes          VARCHAR(2000) NOT NULL,
    next_steps     VARCHAR(1000) NOT NULL DEFAULT '',
    author_name    VARCHAR(100)  NOT NULL,
    updated_at     TIMESTAMPTZ   NOT NULL,
    PRIMARY KEY (reservation_id, day)
);

INSERT INTO user_permissions(user_id, permission)
SELECT u.id, p.permission
FROM users u
         JOIN (VALUES ('LEADER', 'RECOMMENDATIONS_ACCESS'),
                      ('LEADER', 'WAITLIST_ACCESS'),
                      ('LEADER', 'FOLLOW_UPS_ACCESS'),
                      ('INCUBATOR', 'RECOMMENDATIONS_ACCESS'),
                      ('INCUBATOR', 'FOLLOW_UPS_ACCESS')) AS p(role, permission) ON p.role = u.role;
