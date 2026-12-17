ALTER TABLE vacancies
    ADD COLUMN max_reservations INTEGER;
ALTER TABLE reservations
    ADD COLUMN stage_id VARCHAR(64);
DROP INDEX IF EXISTS uq_active_reservation_vacancy;
UPDATE vacancies
SET status='OPEN'
WHERE status = 'RESERVED';
DELETE FROM vacancy_requirements
WHERE vacancy_id IN ('v-001', 'v-002')
  AND vacancy_id NOT IN (SELECT vacancy_id FROM reservations UNION SELECT vacancy_id FROM interests);
DELETE FROM vacancies
WHERE id IN ('v-001', 'v-002')
  AND id NOT IN (SELECT vacancy_id FROM reservations UNION SELECT vacancy_id FROM interests);

CREATE TABLE users
(
    id            VARCHAR(64) PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(254) NOT NULL UNIQUE,
    job_title     VARCHAR(80)  NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    password_hash VARCHAR(255) NOT NULL
);
CREATE TABLE user_permissions
(
    user_id    VARCHAR(64) NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    permission VARCHAR(40) NOT NULL,
    PRIMARY KEY (user_id, permission)
);
CREATE TABLE process_stages
(
    id          VARCHAR(64) PRIMARY KEY,
    name        VARCHAR(60) NOT NULL,
    description VARCHAR(300),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE UNIQUE INDEX uq_process_stage_lower_name ON process_stages (lower(name));
CREATE TABLE vacancy_stages
(
    vacancy_id VARCHAR(64) NOT NULL REFERENCES vacancies (id) ON DELETE CASCADE,
    stage_id   VARCHAR(64) NOT NULL REFERENCES process_stages (id),
    position   INTEGER     NOT NULL,
    PRIMARY KEY (vacancy_id, stage_id),
    UNIQUE (vacancy_id, position)
);
CREATE TABLE cohorts
(
    id                VARCHAR(64) PRIMARY KEY,
    name              VARCHAR(100) NOT NULL,
    description       VARCHAR(500),
    syllabus          VARCHAR(2000),
    enrollment_start  TIMESTAMPTZ,
    enrollment_end    TIMESTAMPTZ,
    capacity          INTEGER,
    completion_points INTEGER      NOT NULL DEFAULT 10,
    status            VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    closed_at         TIMESTAMPTZ
);
CREATE TABLE cohort_skills
(
    cohort_id VARCHAR(64) NOT NULL REFERENCES cohorts (id) ON DELETE CASCADE,
    skill_id  VARCHAR(64) NOT NULL,
    PRIMARY KEY (cohort_id, skill_id)
);
CREATE TABLE participants
(
    id            VARCHAR(64) PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(254) NOT NULL UNIQUE,
    birth_date    DATE,
    city          VARCHAR(80),
    bio           VARCHAR(500),
    linkedin_url  VARCHAR(300) NOT NULL DEFAULT '',
    portfolio_url VARCHAR(300) NOT NULL DEFAULT '',
    photo_url     VARCHAR(500) NOT NULL DEFAULT ''
);
CREATE UNIQUE INDEX uq_user_lower_email ON users (lower(email));
CREATE UNIQUE INDEX uq_participant_lower_email ON participants (lower(email));
CREATE TABLE participant_target_roles
(
    participant_id VARCHAR(64)  NOT NULL REFERENCES participants (id) ON DELETE CASCADE,
    position       INTEGER      NOT NULL,
    target_role    VARCHAR(100) NOT NULL,
    PRIMARY KEY (participant_id, position)
);
CREATE TABLE participant_cohorts
(
    participant_id VARCHAR(64) NOT NULL REFERENCES participants (id) ON DELETE CASCADE,
    cohort_id      VARCHAR(64) NOT NULL REFERENCES cohorts (id),
    PRIMARY KEY (participant_id, cohort_id)
);
CREATE TABLE participant_skills
(
    participant_id VARCHAR(64) NOT NULL REFERENCES participants (id) ON DELETE CASCADE,
    skill_id       VARCHAR(64) NOT NULL,
    level          INTEGER     NOT NULL CHECK (level BETWEEN 0 AND 5),
    PRIMARY KEY (participant_id, skill_id)
);
CREATE TABLE evolutions
(
    id             VARCHAR(64) PRIMARY KEY,
    participant_id VARCHAR(64)   NOT NULL REFERENCES participants (id),
    cohort_id      VARCHAR(64)   NOT NULL REFERENCES cohorts (id),
    activity       TEXT          NOT NULL,
    score          NUMERIC(4, 2) NOT NULL CHECK (score BETWEEN 0 AND 10),
    feedback       TEXT          NOT NULL DEFAULT '',
    created_at     TIMESTAMPTZ   NOT NULL,
    updated_at     TIMESTAMPTZ   NOT NULL
);
CREATE TABLE evolution_skill_levels
(
    evolution_id VARCHAR(64) NOT NULL REFERENCES evolutions (id) ON DELETE CASCADE,
    skill_id     VARCHAR(64) NOT NULL,
    level        INTEGER     NOT NULL CHECK (level BETWEEN 0 AND 5),
    PRIMARY KEY (evolution_id, skill_id)
);
CREATE TABLE dossiers
(
    id               VARCHAR(64) PRIMARY KEY,
    participant_id   VARCHAR(64)   NOT NULL REFERENCES participants (id),
    title            VARCHAR(100)  NOT NULL,
    summary          VARCHAR(2000) NOT NULL,
    strengths        VARCHAR(1000) NOT NULL DEFAULT '',
    improvements     VARCHAR(1000) NOT NULL DEFAULT '',
    author_name      VARCHAR(100)  NOT NULL,
    author_job_title VARCHAR(80)   NOT NULL,
    created_at       TIMESTAMPTZ   NOT NULL
);

INSERT INTO process_stages(id, name, description, created_at)
VALUES ('IN_REVIEW', 'Em avaliação', 'Análise do perfil e da compatibilidade', '2026-09-01T12:00:00Z'),
       ('INTERVIEW', 'Entrevista', 'Conversa com a liderança da área', '2026-09-01T12:01:00Z'),
       ('TECH_TEST', 'Teste técnico', 'Desafio prático da vaga', '2026-09-01T12:02:00Z'),
       ('OFFER', 'Proposta', 'Envio da proposta de contratação', '2026-09-01T12:03:00Z');
INSERT INTO vacancy_stages(vacancy_id, stage_id, position)
SELECT v.id, s.stage_id, s.position
FROM vacancies v
         CROSS JOIN (VALUES ('IN_REVIEW', 0),
                            ('INTERVIEW', 1),
                            ('OFFER', 2)) AS s(stage_id, position);
UPDATE reservations
SET stage_id = CASE status
                   WHEN 'HIRED' THEN 'HIRED'
                   WHEN 'REJECTED' THEN 'REJECTED'
                   ELSE 'IN_REVIEW'
    END;
