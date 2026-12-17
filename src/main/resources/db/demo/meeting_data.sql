INSERT INTO meetings(id, code, title, notes, starts_at, ends_at, status, host_id, participant_id, vacancy_id, created_at,
                     updated_at)
SELECT m.id, m.code, m.title, '', m.starts_at, m.starts_at + m.minutes * INTERVAL '1 minute', 'SCHEDULED', 'u-002',
       m.participant_id, m.vacancy_id, date_trunc('second', now()), date_trunc('second', now())
FROM (VALUES ('m-001', replace(left(gen_random_uuid()::text, 23), '-', ''), 'Entrevista técnica',
              date_bin('15 minutes', now(), TIMESTAMPTZ '2026-01-01T00:00:00Z'), 60, 'p-007', 'v-001'),
             ('m-002', replace(left(gen_random_uuid()::text, 23), '-', ''), 'Alinhamento da turma',
              ((now() AT TIME ZONE 'America/Sao_Paulo')::date + 1 + TIME '14:00') AT TIME ZONE 'America/Sao_Paulo', 45,
              NULL, NULL),
             ('m-003', replace(left(gen_random_uuid()::text, 23), '-', ''), 'Conversa sobre a vaga',
              ((now() AT TIME ZONE 'America/Sao_Paulo')::date - 1 + TIME '10:00') AT TIME ZONE 'America/Sao_Paulo', 30,
              'p-003', 'v-002')) AS m(id, code, title, starts_at, minutes, participant_id, vacancy_id)
WHERE EXISTS (SELECT 1 FROM users WHERE id = 'u-002');

INSERT INTO meeting_attendees(meeting_id, user_id)
SELECT a.meeting_id, a.user_id
FROM (VALUES ('m-002', 'u-001'), ('m-002', 'u-003'), ('m-003', 'u-001')) AS a(meeting_id, user_id)
         JOIN meetings m ON m.id = a.meeting_id;
