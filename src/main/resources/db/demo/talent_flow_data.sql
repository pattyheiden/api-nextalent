INSERT INTO vacancies(id, number, title, company_name, leader_id, status)
VALUES ('v-003', 1003, 'Analista de Dados', 'Demo Company', 'l-001', 'FILLED'),
       ('v-004', 1004, 'Analista de BI', 'Demo Company', 'l-001', 'FILLED'),
       ('v-005', 1005, 'Analista DevOps', 'Demo Company', 'l-001', 'FILLED'),
       ('v-006', 1006, 'Assistente de Dados', 'Demo Company', 'l-001', 'FILLED'),
       ('v-007', 1007, 'Desenvolvedor Flutter', 'Demo Company', 'l-001', 'FILLED'),
       ('v-008', 1008, 'Desenvolvedor Mobile', 'Demo Company', 'l-001', 'FILLED'),
       ('v-009', 1009, 'Full Stack Developer', 'Demo Company', 'l-001', 'OPEN');
INSERT INTO vacancy_requirements(vacancy_id, skill_id, category, min_level)
VALUES ('v-003', 'sql', 'TECHNICAL', 3),
       ('v-003', 'teamwork', 'BEHAVIORAL', 3),
       ('v-004', 'sql', 'TECHNICAL', 3),
       ('v-004', 'communication', 'BEHAVIORAL', 4),
       ('v-005', 'docker', 'TECHNICAL', 3),
       ('v-005', 'teamwork', 'BEHAVIORAL', 3),
       ('v-006', 'python', 'TECHNICAL', 2),
       ('v-006', 'teamwork', 'BEHAVIORAL', 3),
       ('v-007', 'flutter', 'TECHNICAL', 3),
       ('v-007', 'creativity', 'BEHAVIORAL', 3),
       ('v-008', 'flutter', 'TECHNICAL', 3),
       ('v-008', 'teamwork', 'BEHAVIORAL', 2),
       ('v-009', 'java', 'TECHNICAL', 3),
       ('v-009', 'sql', 'TECHNICAL', 3),
       ('v-009', 'communication', 'BEHAVIORAL', 3);
INSERT INTO vacancy_stages(vacancy_id, stage_id, position)
SELECT v.id, s.stage_id, s.position
FROM vacancies v
         CROSS JOIN (VALUES ('IN_REVIEW', 0), ('INTERVIEW', 1), ('OFFER', 2)) AS s(stage_id, position)
WHERE v.id BETWEEN 'v-003' AND 'v-009';

INSERT INTO reservation_evaluations(reservation_id, notes, communication, technical, experience, culture_fit, motivation,
                                    interest_percent, author_name, author_job_title, updated_at)
VALUES ('r-001',
        'Explicou bem os projetos em Java e SQL. Quer crescer na área de dados e pode começar em janeiro.',
        5, 4, 4, 4, 4, 84, 'Rafael Lima', 'Líder de área', '2026-12-07T16:00:00Z');

INSERT INTO reservations(id, participant_id, vacancy_id, leader_id, status, stage_id, created_at, updated_at, version)
SELECT h.id, h.participant_id, h.vacancy_id, 'l-001', 'HIRED', 'HIRED', h.hired_at - INTERVAL '15 days', h.hired_at, 0
FROM (SELECT x.id, x.participant_id, x.vacancy_id,
             ((now() AT TIME ZONE 'America/Sao_Paulo')::date - x.current_day + 1 + TIME '09:00')
                 AT TIME ZONE 'America/Sao_Paulo' AS hired_at
      FROM (VALUES ('r-003', 'p-008', 'v-003', 64),
                   ('r-004', 'p-010', 'v-004', 33),
                   ('r-005', 'p-011', 'v-005', 12),
                   ('r-006', 'p-015', 'v-006', 56),
                   ('r-007', 'p-009', 'v-007', 85),
                   ('r-008', 'p-013', 'v-008', 118)) AS x(id, participant_id, vacancy_id, current_day)) h;

INSERT INTO follow_ups(reservation_id, hired_date, start_date, status)
SELECT id,
       (updated_at AT TIME ZONE 'America/Sao_Paulo')::date,
       (updated_at AT TIME ZONE 'America/Sao_Paulo')::date,
       CASE id WHEN 'r-008' THEN 'CONFIRMED' ELSE 'IN_PROGRESS' END
FROM reservations
WHERE id BETWEEN 'r-003' AND 'r-008';

INSERT INTO follow_up_reviews(reservation_id, day, adaptation, delivery, learning, autonomy, engagement, percent, notes,
                              next_steps, author_name, updated_at)
SELECT x.id, x.day, x.adaptation, x.delivery, x.learning, x.autonomy, x.engagement,
       (x.adaptation + x.delivery + x.learning + x.autonomy + x.engagement) * 4,
       x.notes, x.next_steps, 'Rafael Lima', r.updated_at + (x.day - 1) * INTERVAL '1 day'
FROM (VALUES ('r-003', 30, 4, 3, 4, 3, 4,
              'Entrou bem no time e aprendeu rápido as bases de dados da área.',
              'Assumir um relatório mensal.'),
             ('r-003', 60, 5, 4, 5, 4, 4,
              'Assumiu os relatórios mensais sem apoio e já ajuda quem está chegando.',
              'Conduzir a próxima reunião de resultados.'),
             ('r-006', 30, 3, 2, 3, 2, 3,
              'Boa relação com o time, mas ainda depende de apoio para concluir as tarefas.',
              'Reforçar Python com o tutor e revisar as entregas toda semana.'),
             ('r-007', 30, 4, 4, 4, 3, 5,
              'Entregou a primeira tela já na segunda semana.',
              'Participar das revisões de código.'),
             ('r-007', 60, 5, 4, 4, 4, 5,
              'Tem autonomia nas tarefas do aplicativo e participa das decisões do time.',
              'Liderar uma entrega pequena.'),
             ('r-008', 30, 3, 3, 4, 3, 4,
              'Começo tranquilo, com boa curiosidade técnica.',
              'Estudar testes automatizados.'),
             ('r-008', 60, 4, 4, 4, 4, 4,
              'Evoluiu nas entregas e na comunicação com o time.',
              'Cuidar de uma funcionalidade completa.'),
             ('r-008', 90, 5, 4, 5, 4, 5,
              'Fechou o período com autonomia e bom relacionamento com a equipe.',
              '')) AS x(id, day, adaptation, delivery, learning, autonomy, engagement, notes, next_steps)
         JOIN reservations r ON r.id = x.id;

INSERT INTO recommendations(id, participant_id, vacancy_id, reason, author_id, author_name, author_job_title, created_at)
VALUES ('rec-001', 'p-003', 'v-001',
        'Conduziu o projeto final da turma e tem a comunicação que a vaga pede. Está pronta para assumir responsabilidade.',
        'u-001', 'Marina Carvalho', 'Tutora', date_trunc('second', now()) - INTERVAL '1 day'),
       ('rec-002', 'p-012', 'v-009',
        'Evoluiu muito em Java nas últimas semanas e aprende rápido. Vale uma conversa, mesmo com SQL em desenvolvimento.',
        'u-001', 'Marina Carvalho', 'Tutora', date_trunc('second', now()) - INTERVAL '2 days'),
       ('rec-003', 'p-007', 'v-001',
        'Tem curiosidade, colabora com todos e está migrando para back-end com muita dedicação.',
        'u-001', 'Marina Carvalho', 'Tutora', date_trunc('second', now()) - INTERVAL '6 days');

INSERT INTO waitlist_entries(id, participant_id, vacancy_id, status, requested_by_id, requested_by_name, created_at, expires_at)
VALUES ('w-001', 'p-005', 'v-002', 'WAITING', 'u-003', 'Paula Mendes', date_trunc('second', now()) - INTERVAL '98 hours', NULL),
       ('w-002', 'p-007', 'v-009', 'WAITING', 'u-003', 'Paula Mendes', date_trunc('second', now()) - INTERVAL '30 hours', NULL),
       ('w-003', 'p-006', 'v-002', 'READY', 'u-002', 'Rafael Lima', date_trunc('second', now()) - INTERVAL '120 hours',
        date_trunc('second', now()) + INTERVAL '31 hours 30 minutes');

UPDATE reservations
SET leader_id = 'u-002'
WHERE EXISTS (SELECT 1 FROM users WHERE id = 'u-002');
