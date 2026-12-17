INSERT INTO vacancies(id, number, title, company_name, leader_id, status)
VALUES ('v-001', 1001, 'Java Developer', 'Demo Company', 'l-001', 'OPEN'),
       ('v-002', 1002, 'Backend Java Developer', 'Demo Company', 'l-001', 'OPEN');
INSERT INTO vacancy_requirements(vacancy_id, skill_id, category, min_level)
VALUES ('v-001', 'java', 'TECHNICAL', 4),
       ('v-001', 'communication', 'BEHAVIORAL', 4),
       ('v-002', 'java', 'TECHNICAL', 4),
       ('v-002', 'communication', 'BEHAVIORAL', 4);
INSERT INTO vacancy_stages(vacancy_id, stage_id, position)
VALUES ('v-001', 'IN_REVIEW', 0),
       ('v-001', 'INTERVIEW', 1),
       ('v-001', 'OFFER', 2),
       ('v-002', 'IN_REVIEW', 0),
       ('v-002', 'TECH_TEST', 1),
       ('v-002', 'INTERVIEW', 2),
       ('v-002', 'OFFER', 3);
INSERT INTO cohorts(id, name, description, syllabus, capacity, completion_points, status)
VALUES ('c-001', 'Turma 01', 'Fundamentos de Java', 'Orientação a objetos, coleções, Spring Boot e APIs REST', 30, 10,
        'IN_PROGRESS'),
       ('c-002', 'Turma 02', 'Fundamentos de Cloud', 'Redes, Linux, containers e deploy em nuvem', 25, 10, 'OPEN'),
       ('c-003', 'Turma 03', 'Dados e SQL', 'Modelagem relacional, SQL e visualização de dados', 20, 10, 'DRAFT'),
       ('c-004', 'Turma 04', 'Lógica de Programação', 'Algoritmos, estruturas de controle e resolução de problemas', 30,
        10, 'CLOSED'),
       ('c-005', 'Turma 05', 'Front-end com JavaScript', 'HTML, CSS, JavaScript e consumo de APIs', 30, 15, 'CLOSED'),
       ('c-006', 'Turma 06', 'Python para Dados', 'Python, pandas, SQL e visualização de dados', 30, 10, 'CLOSED'),
       ('c-007', 'Turma 07', 'Docker e DevOps', 'Containers, pipelines de entrega e Linux', 30, 15, 'CLOSED'),
       ('c-008', 'Turma 08', 'Flutter Mobile', 'Widgets, gerenciamento de estado, APIs e publicação', 30, 20, 'CLOSED'),
       ('c-009', 'Turma 09', 'Carreira e Soft Skills', 'Comunicação, pitch, liderança e entrevistas', 30, 10, 'CLOSED'),
       ('c-010', 'Turma 10', 'Liderança Tech', 'Gestão de times, feedback e tomada de decisão', NULL, 10,
        'OPEN') ON CONFLICT DO NOTHING;
INSERT INTO cohort_skills(cohort_id, skill_id)
VALUES ('c-001', 'java'),
       ('c-001', 'communication'),
       ('c-002', 'cloud'),
       ('c-002', 'linux'),
       ('c-003', 'sql'),
       ('c-004', 'problem_solving'),
       ('c-004', 'java'),
       ('c-005', 'javascript'),
       ('c-005', 'teamwork'),
       ('c-006', 'python'),
       ('c-006', 'sql'),
       ('c-007', 'docker'),
       ('c-007', 'linux'),
       ('c-008', 'flutter'),
       ('c-008', 'creativity'),
       ('c-009', 'communication'),
       ('c-009', 'leadership'),
       ('c-010', 'leadership'),
       ('c-010', 'teamwork') ON CONFLICT DO NOTHING;
INSERT INTO participants(id, name, email, birth_date, city, bio, linkedin_url, portfolio_url, photo_url)
VALUES ('p-001', 'Alex Demo', 'alex@example.com', '2002-03-14', 'Blumenau, SC', 'Estudante de tecnologia', '', '', ''),
       ('p-002', 'Sam Demo', 'sam@example.com', '2001-07-22', 'Gaspar, SC', 'Estudante de tecnologia', '', '', ''),
       ('p-003', 'Amanda', 'amanda@example.com', '2001-05-09', 'Blumenau, SC',
        'Participante da incubadora com foco em Tech Lead', '', '', 'assets/avatars/amanda.png'),
       ('p-004', 'Emerson', 'emerson@example.com', '1999-11-02', 'Blumenau, SC',
        'Participante da incubadora com foco em Desenvolvimento Flutter', '', '', 'assets/avatars/emerson.png'),
       ('p-005', 'Beatriz', 'beatriz@example.com', '2002-08-17', 'Pomerode, SC',
        'Participante da incubadora com foco em Back-end Java', '', '', 'assets/avatars/beatriz.webp'),
       ('p-006', 'Vinicius', 'vinicius@example.com', '2000-02-25', 'Indaial, SC',
        'Participante da incubadora com foco em Back-end .NET', '', '', 'assets/avatars/vinicius.png'),
       ('p-007', 'Lucas Andrade', 'lucas@example.com', '2003-01-30', 'Blumenau, SC',
        'Participante da incubadora com foco em Front-end', '', '', ''),
       ('p-008', 'Mariana Souza', 'mariana@example.com', '1998-06-12', 'Brusque, SC',
        'Participante da incubadora com foco em Dados', '', '', ''),
       ('p-009', 'Pedro Henrique Alves', 'pedro@example.com', '2004-09-05', 'Timbó, SC',
        'Participante da incubadora com foco em Mobile', '', '', ''),
       ('p-010', 'Juliana Costa', 'juliana@example.com', '1997-12-19', 'Blumenau, SC',
        'Participante da incubadora com foco em Analista de Dados', '', '', ''),
       ('p-011', 'Gabriel Martins', 'gabriel@example.com', '2001-04-27', 'Itajaí, SC',
        'Participante da incubadora com foco em DevOps', '', '', ''),
       ('p-012', 'Larissa Pereira', 'larissa@example.com', '2003-10-08', 'Gaspar, SC',
        'Participante da incubadora com foco em Back-end Java', '', '', ''),
       ('p-013', 'Thiago Ribeiro', 'thiago@example.com', '2005-02-14', 'Blumenau, SC',
        'Participante da incubadora com foco em Mobile', '', '', ''),
       ('p-014', 'Camila Rocha', 'camila@example.com', '2002-11-23', 'Indaial, SC',
        'Participante da incubadora com foco em tecnologia', '', '', ''),
       ('p-015', 'Felipe Santos', 'felipe@example.com', '1996-08-01', 'Joinville, SC',
        'Participante da incubadora com foco em Dados', '', '', ''),
       ('p-016', 'Isabela Ferreira', 'isabela@example.com', '2004-05-16', 'Blumenau, SC',
        'Participante da incubadora com foco em Desenvolvimento Java', '', '', '') ON CONFLICT DO NOTHING;
INSERT INTO participant_cohorts(participant_id, cohort_id)
VALUES ('p-001', 'c-001'),
       ('p-002', 'c-001'),
       ('p-003', 'c-001'),
       ('p-003', 'c-004'),
       ('p-003', 'c-005'),
       ('p-003', 'c-006'),
       ('p-003', 'c-007'),
       ('p-003', 'c-008'),
       ('p-003', 'c-009'),
       ('p-004', 'c-001'),
       ('p-004', 'c-005'),
       ('p-004', 'c-006'),
       ('p-004', 'c-007'),
       ('p-004', 'c-008'),
       ('p-004', 'c-009'),
       ('p-005', 'c-001'),
       ('p-005', 'c-006'),
       ('p-005', 'c-007'),
       ('p-005', 'c-008'),
       ('p-005', 'c-009'),
       ('p-006', 'c-001'),
       ('p-006', 'c-007'),
       ('p-006', 'c-008'),
       ('p-006', 'c-009'),
       ('p-007', 'c-001'),
       ('p-007', 'c-004'),
       ('p-007', 'c-005'),
       ('p-008', 'c-001'),
       ('p-008', 'c-006'),
       ('p-008', 'c-007'),
       ('p-009', 'c-005'),
       ('p-009', 'c-008'),
       ('p-010', 'c-001'),
       ('p-010', 'c-009'),
       ('p-011', 'c-007'),
       ('p-012', 'c-001'),
       ('p-012', 'c-004'),
       ('p-013', 'c-008'),
       ('p-014', 'c-001'),
       ('p-015', 'c-006'),
       ('p-016', 'c-001') ON CONFLICT DO NOTHING;
INSERT INTO participant_target_roles(participant_id, position, target_role)
SELECT p.id, x.pos, x.role
FROM (VALUES ('p-001', 0, 'Desenvolvedor Java'),
             ('p-003', 0, 'Tech Lead'),
             ('p-003', 1, 'Full Stack'),
             ('p-004', 0, 'Desenvolvimento Flutter'),
             ('p-004', 1, 'Front-end'),
             ('p-005', 0, 'Back-end Java'),
             ('p-005', 1, 'Dados'),
             ('p-006', 0, 'Back-end .NET'),
             ('p-007', 0, 'Front-end'),
             ('p-008', 0, 'Dados'),
             ('p-009', 0, 'Mobile'),
             ('p-010', 0, 'Analista de Dados'),
             ('p-011', 0, 'DevOps'),
             ('p-012', 0, 'Back-end Java'),
             ('p-013', 0, 'Mobile'),
             ('p-015', 0, 'Dados'),
             ('p-016', 0, 'Desenvolvimento Java')) AS x(id, pos, role)
         JOIN participants p ON p.id = x.id ON CONFLICT DO NOTHING;
INSERT INTO participant_skills(participant_id, skill_id, level)
VALUES ('p-001', 'java', 4),
       ('p-001', 'communication', 3),
       ('p-002', 'java', 2),
       ('p-002', 'communication', 4),
       ('p-003', 'java', 5),
       ('p-003', 'sql', 4),
       ('p-003', 'flutter', 5),
       ('p-003', 'cloud', 4),
       ('p-003', 'python', 4),
       ('p-003', 'javascript', 5),
       ('p-003', 'docker', 4),
       ('p-003', 'communication', 5),
       ('p-003', 'teamwork', 5),
       ('p-003', 'leadership', 5),
       ('p-003', 'problem_solving', 5),
       ('p-003', 'creativity', 4),
       ('p-004', 'flutter', 5),
       ('p-004', 'javascript', 5),
       ('p-004', 'java', 4),
       ('p-004', 'sql', 4),
       ('p-004', 'docker', 4),
       ('p-004', 'linux', 3),
       ('p-004', 'communication', 4),
       ('p-004', 'teamwork', 5),
       ('p-004', 'leadership', 4),
       ('p-004', 'problem_solving', 5),
       ('p-004', 'creativity', 5),
       ('p-005', 'java', 4),
       ('p-005', 'sql', 5),
       ('p-005', 'python', 5),
       ('p-005', 'docker', 4),
       ('p-005', 'linux', 4),
       ('p-005', 'flutter', 3),
       ('p-005', 'communication', 5),
       ('p-005', 'teamwork', 4),
       ('p-005', 'leadership', 4),
       ('p-005', 'creativity', 4),
       ('p-006', 'dotnet', 5),
       ('p-006', 'java', 4),
       ('p-006', 'sql', 4),
       ('p-006', 'docker', 4),
       ('p-006', 'linux', 4),
       ('p-006', 'cloud', 3),
       ('p-006', 'teamwork', 4),
       ('p-006', 'problem_solving', 4),
       ('p-006', 'communication', 3),
       ('p-007', 'java', 3),
       ('p-007', 'javascript', 4),
       ('p-007', 'sql', 3),
       ('p-007', 'python', 2),
       ('p-007', 'teamwork', 4),
       ('p-007', 'communication', 3),
       ('p-007', 'problem_solving', 3),
       ('p-007', 'creativity', 3),
       ('p-008', 'python', 4),
       ('p-008', 'sql', 4),
       ('p-008', 'docker', 3),
       ('p-008', 'linux', 3),
       ('p-008', 'communication', 4),
       ('p-008', 'teamwork', 3),
       ('p-008', 'problem_solving', 3),
       ('p-009', 'javascript', 3),
       ('p-009', 'flutter', 3),
       ('p-009', 'java', 2),
       ('p-009', 'creativity', 4),
       ('p-009', 'teamwork', 3),
       ('p-009', 'communication', 3),
       ('p-010', 'communication', 5),
       ('p-010', 'leadership', 4),
       ('p-010', 'teamwork', 4),
       ('p-010', 'java', 2),
       ('p-010', 'sql', 3),
       ('p-010', 'python', 2),
       ('p-011', 'docker', 3),
       ('p-011', 'linux', 3),
       ('p-011', 'cloud', 2),
       ('p-011', 'problem_solving', 3),
       ('p-011', 'teamwork', 3),
       ('p-012', 'java', 3),
       ('p-012', 'problem_solving', 3),
       ('p-012', 'communication', 3),
       ('p-012', 'sql', 2),
       ('p-012', 'creativity', 3),
       ('p-013', 'flutter', 3),
       ('p-013', 'javascript', 2),
       ('p-013', 'creativity', 3),
       ('p-013', 'teamwork', 2),
       ('p-014', 'java', 2),
       ('p-014', 'sql', 2),
       ('p-014', 'communication', 3),
       ('p-014', 'teamwork', 3),
       ('p-015', 'python', 2),
       ('p-015', 'sql', 3),
       ('p-015', 'problem_solving', 2),
       ('p-015', 'teamwork', 3),
       ('p-016', 'java', 3),
       ('p-016', 'communication', 4),
       ('p-016', 'creativity', 3) ON CONFLICT DO NOTHING;
INSERT INTO reservations(id, participant_id, vacancy_id, leader_id, status, stage_id, created_at, updated_at, version)
SELECT 'r-001',
       'p-005',
       'v-001',
       'l-001',
       'RESERVED',
       'INTERVIEW',
       '2026-12-02T14:00:00Z',
       '2026-12-07T16:00:00Z',
       0 WHERE NOT EXISTS(SELECT 1 FROM reservations WHERE id='r-001') AND NOT EXISTS(SELECT 1 FROM reservations WHERE participant_id='p-005' AND status IN ('RESERVED','HIRED'));
INSERT INTO reservations(id, participant_id, vacancy_id, leader_id, status, stage_id, created_at, updated_at, version)
SELECT 'r-002',
       'p-007',
       'v-001',
       'l-001',
       'RESERVED',
       'IN_REVIEW',
       '2026-12-04T10:00:00Z',
       '2026-12-04T10:00:00Z',
       0 WHERE NOT EXISTS(SELECT 1 FROM reservations WHERE id='r-002') AND NOT EXISTS(SELECT 1 FROM reservations WHERE participant_id='p-007' AND status IN ('RESERVED','HIRED'));
UPDATE cohorts
SET enrollment_start='2026-10-01T03:00:00Z',
    enrollment_end='2026-11-01T02:59:59Z'
WHERE id = 'c-001';
UPDATE cohorts
SET enrollment_start='2026-12-01T03:00:00Z',
    enrollment_end='2027-01-01T02:59:59Z'
WHERE id = 'c-002';
UPDATE cohorts
SET enrollment_start='2025-02-01T03:00:00Z',
    enrollment_end='2025-02-28T03:00:00Z',
    closed_at='2025-06-27T21:00:00Z'
WHERE id = 'c-004';
UPDATE cohorts
SET enrollment_start='2025-05-01T03:00:00Z',
    enrollment_end='2025-05-28T03:00:00Z',
    closed_at='2025-09-26T21:00:00Z'
WHERE id = 'c-005';
UPDATE cohorts
SET enrollment_start='2025-08-01T03:00:00Z',
    enrollment_end='2025-08-28T03:00:00Z',
    closed_at='2025-12-12T21:00:00Z'
WHERE id = 'c-006';
UPDATE cohorts
SET enrollment_start='2025-11-01T03:00:00Z',
    enrollment_end='2025-11-28T03:00:00Z',
    closed_at='2026-03-27T21:00:00Z'
WHERE id = 'c-007';
UPDATE cohorts
SET enrollment_start='2026-02-01T03:00:00Z',
    enrollment_end='2026-02-28T03:00:00Z',
    closed_at='2026-06-26T21:00:00Z'
WHERE id = 'c-008';
UPDATE cohorts
SET enrollment_start='2026-05-01T03:00:00Z',
    enrollment_end='2026-05-28T03:00:00Z',
    closed_at='2026-09-25T21:00:00Z'
WHERE id = 'c-009';
UPDATE cohorts
SET enrollment_start='2026-12-01T03:00:00Z',
    enrollment_end='2027-02-01T02:59:59Z'
WHERE id = 'c-010';

INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-001', 'p-001', 'c-001', 'Java fundamentals', 7.0, 'Solid basics, keep practicing', '2026-11-10T13:00:00Z',
        '2026-11-10T13:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-002', 'p-001', 'c-001', 'Team dynamics', 7.5, 'Good participation', '2026-11-20T13:00:00Z',
        '2026-11-20T13:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-003', 'p-001', 'c-001', 'REST API', 9.0, 'Good teamwork', '2026-12-02T13:00:00Z',
        '2026-12-02T13:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-006', 'p-001', 'c-001', 'Mentoria interna', 8.0, 'Pronto para entrevistas técnicas', '2026-12-04T13:00:00Z',
        '2026-12-04T13:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-004', 'p-002', 'c-001', 'Java fundamentals', 6.0, 'Needs more practice with OOP', '2026-11-10T13:00:00Z',
        '2026-11-10T13:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-005', 'p-002', 'c-001', 'Pitch presentation', 9.5, 'Excellent communication', '2026-11-27T13:00:00Z',
        '2026-11-27T13:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-003-1', 'p-003', 'c-004', 'Lógica de Programação: avaliação prática', 10.0,
        'Excelente entrega, referência para a turma', '2025-04-18T21:00:00Z',
        '2025-04-18T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-003-2', 'p-003', 'c-004', 'Lógica de Programação: projeto final', 9.4, 'Entrega muito consistente',
        '2025-06-02T21:00:00Z', '2025-06-02T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-003-3', 'p-003', 'c-005', 'Front-end com JavaScript: avaliação prática', 10.0,
        'Excelente entrega, referência para a turma', '2025-07-18T21:00:00Z',
        '2025-07-18T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-003-4', 'p-003', 'c-005', 'Front-end com JavaScript: projeto final', 9.4, 'Entrega muito consistente',
        '2025-09-01T21:00:00Z', '2025-09-01T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-003-5', 'p-003', 'c-006', 'Python para Dados: avaliação prática', 10.0,
        'Excelente entrega, referência para a turma', '2025-10-03T21:00:00Z',
        '2025-10-03T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-003-6', 'p-003', 'c-006', 'Python para Dados: projeto final', 9.4, 'Entrega muito consistente',
        '2025-11-17T21:00:00Z', '2025-11-17T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-003-7', 'p-003', 'c-007', 'Docker e DevOps: avaliação prática', 10.0,
        'Excelente entrega, referência para a turma', '2026-01-16T21:00:00Z',
        '2026-01-16T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-003-8', 'p-003', 'c-007', 'Docker e DevOps: projeto final', 9.4, 'Entrega muito consistente',
        '2026-03-02T21:00:00Z', '2026-03-02T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-003-9', 'p-003', 'c-008', 'Flutter Mobile: avaliação prática', 10.0,
        'Excelente entrega, referência para a turma', '2026-04-17T21:00:00Z',
        '2026-04-17T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-003-10', 'p-003', 'c-008', 'Flutter Mobile: projeto final', 9.4, 'Entrega muito consistente',
        '2026-06-01T21:00:00Z', '2026-06-01T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-003-11', 'p-003', 'c-009', 'Carreira e Soft Skills: avaliação prática', 10.0,
        'Excelente entrega, referência para a turma', '2026-07-17T21:00:00Z',
        '2026-07-17T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-003-12', 'p-003', 'c-009', 'Carreira e Soft Skills: projeto final', 9.4, 'Entrega muito consistente',
        '2026-08-31T21:00:00Z', '2026-08-31T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-003-13', 'p-003', 'c-001', 'Fundamentos de Java: exercícios', 9.7,
        'Excelente entrega, referência para a turma', '2026-11-25T13:00:00Z',
        '2026-11-25T13:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-004-1', 'p-004', 'c-005', 'Front-end com JavaScript: avaliação prática', 9.8,
        'Excelente entrega, referência para a turma', '2025-07-18T21:00:00Z',
        '2025-07-18T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-004-2', 'p-004', 'c-005', 'Front-end com JavaScript: projeto final', 9.2, 'Entrega muito consistente',
        '2025-09-01T21:00:00Z', '2025-09-01T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-004-3', 'p-004', 'c-006', 'Python para Dados: avaliação prática', 9.8,
        'Excelente entrega, referência para a turma', '2025-10-03T21:00:00Z',
        '2025-10-03T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-004-4', 'p-004', 'c-006', 'Python para Dados: projeto final', 9.2, 'Entrega muito consistente',
        '2025-11-17T21:00:00Z', '2025-11-17T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-004-5', 'p-004', 'c-007', 'Docker e DevOps: avaliação prática', 9.8,
        'Excelente entrega, referência para a turma', '2026-01-16T21:00:00Z',
        '2026-01-16T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-004-6', 'p-004', 'c-007', 'Docker e DevOps: projeto final', 9.2, 'Entrega muito consistente',
        '2026-03-02T21:00:00Z', '2026-03-02T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-004-7', 'p-004', 'c-008', 'Flutter Mobile: avaliação prática', 9.8,
        'Excelente entrega, referência para a turma', '2026-04-17T21:00:00Z',
        '2026-04-17T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-004-8', 'p-004', 'c-008', 'Flutter Mobile: projeto final', 9.2, 'Entrega muito consistente',
        '2026-06-01T21:00:00Z', '2026-06-01T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-004-9', 'p-004', 'c-009', 'Carreira e Soft Skills: avaliação prática', 9.8,
        'Excelente entrega, referência para a turma', '2026-07-17T21:00:00Z',
        '2026-07-17T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-004-10', 'p-004', 'c-009', 'Carreira e Soft Skills: projeto final', 9.2, 'Entrega muito consistente',
        '2026-08-31T21:00:00Z', '2026-08-31T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-004-11', 'p-004', 'c-001', 'Fundamentos de Java: exercícios', 9.5,
        'Excelente entrega, referência para a turma', '2026-11-25T13:00:00Z',
        '2026-11-25T13:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-005-1', 'p-005', 'c-006', 'Python para Dados: avaliação prática', 9.6,
        'Excelente entrega, referência para a turma', '2025-10-03T21:00:00Z',
        '2025-10-03T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-005-2', 'p-005', 'c-006', 'Python para Dados: projeto final', 9.0, 'Entrega muito consistente',
        '2025-11-17T21:00:00Z', '2025-11-17T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-005-3', 'p-005', 'c-007', 'Docker e DevOps: avaliação prática', 9.6,
        'Excelente entrega, referência para a turma', '2026-01-16T21:00:00Z',
        '2026-01-16T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-005-4', 'p-005', 'c-007', 'Docker e DevOps: projeto final', 9.0, 'Entrega muito consistente',
        '2026-03-02T21:00:00Z', '2026-03-02T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-005-5', 'p-005', 'c-008', 'Flutter Mobile: avaliação prática', 9.6,
        'Excelente entrega, referência para a turma', '2026-04-17T21:00:00Z',
        '2026-04-17T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-005-6', 'p-005', 'c-008', 'Flutter Mobile: projeto final', 9.0, 'Entrega muito consistente',
        '2026-06-01T21:00:00Z', '2026-06-01T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-005-7', 'p-005', 'c-009', 'Carreira e Soft Skills: avaliação prática', 9.6,
        'Excelente entrega, referência para a turma', '2026-07-17T21:00:00Z',
        '2026-07-17T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-005-8', 'p-005', 'c-009', 'Carreira e Soft Skills: projeto final', 9.0, 'Entrega muito consistente',
        '2026-08-31T21:00:00Z', '2026-08-31T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-005-9', 'p-005', 'c-001', 'Fundamentos de Java: exercícios', 9.3, 'Entrega muito consistente',
        '2026-11-25T13:00:00Z', '2026-11-25T13:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-006-1', 'p-006', 'c-007', 'Docker e DevOps: avaliação prática', 9.4, 'Entrega muito consistente',
        '2026-01-16T21:00:00Z', '2026-01-16T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-006-2', 'p-006', 'c-007', 'Docker e DevOps: projeto final', 8.8, 'Bom resultado, segue evoluindo',
        '2026-03-02T21:00:00Z', '2026-03-02T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-006-3', 'p-006', 'c-008', 'Flutter Mobile: avaliação prática', 9.4, 'Entrega muito consistente',
        '2026-04-17T21:00:00Z', '2026-04-17T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-006-4', 'p-006', 'c-008', 'Flutter Mobile: projeto final', 8.8, 'Bom resultado, segue evoluindo',
        '2026-06-01T21:00:00Z', '2026-06-01T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-006-5', 'p-006', 'c-009', 'Carreira e Soft Skills: avaliação prática', 9.4, 'Entrega muito consistente',
        '2026-07-17T21:00:00Z', '2026-07-17T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-006-6', 'p-006', 'c-009', 'Carreira e Soft Skills: projeto final', 8.8, 'Bom resultado, segue evoluindo',
        '2026-08-31T21:00:00Z', '2026-08-31T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-006-7', 'p-006', 'c-001', 'Fundamentos de Java: exercícios', 9.1, 'Entrega muito consistente',
        '2026-11-25T13:00:00Z', '2026-11-25T13:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-007-1', 'p-007', 'c-004', 'Lógica de Programação: avaliação prática', 9.2, 'Entrega muito consistente',
        '2025-04-18T21:00:00Z', '2025-04-18T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-007-2', 'p-007', 'c-004', 'Lógica de Programação: projeto final', 8.6, 'Bom resultado, segue evoluindo',
        '2025-06-02T21:00:00Z', '2025-06-02T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-007-3', 'p-007', 'c-005', 'Front-end com JavaScript: avaliação prática', 9.2, 'Entrega muito consistente',
        '2025-07-18T21:00:00Z', '2025-07-18T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-007-4', 'p-007', 'c-005', 'Front-end com JavaScript: projeto final', 8.6, 'Bom resultado, segue evoluindo',
        '2025-09-01T21:00:00Z', '2025-09-01T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-007-5', 'p-007', 'c-001', 'Fundamentos de Java: exercícios', 8.9, 'Bom resultado, segue evoluindo',
        '2026-11-25T13:00:00Z', '2026-11-25T13:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-008-1', 'p-008', 'c-006', 'Python para Dados: avaliação prática', 8.9, 'Bom resultado, segue evoluindo',
        '2025-10-03T21:00:00Z', '2025-10-03T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-008-2', 'p-008', 'c-006', 'Python para Dados: projeto final', 8.3, 'Bom resultado, segue evoluindo',
        '2025-11-17T21:00:00Z', '2025-11-17T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-008-3', 'p-008', 'c-007', 'Docker e DevOps: avaliação prática', 8.9, 'Bom resultado, segue evoluindo',
        '2026-01-16T21:00:00Z', '2026-01-16T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-008-4', 'p-008', 'c-007', 'Docker e DevOps: projeto final', 8.3, 'Bom resultado, segue evoluindo',
        '2026-03-02T21:00:00Z', '2026-03-02T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-008-5', 'p-008', 'c-001', 'Fundamentos de Java: exercícios', 8.6, 'Bom resultado, segue evoluindo',
        '2026-11-25T13:00:00Z', '2026-11-25T13:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-009-1', 'p-009', 'c-005', 'Front-end com JavaScript: avaliação prática', 8.5,
        'Bom resultado, segue evoluindo', '2025-07-18T21:00:00Z', '2025-07-18T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-009-2', 'p-009', 'c-005', 'Front-end com JavaScript: projeto final', 7.9,
        'Atende ao esperado, pode aprofundar', '2025-09-01T21:00:00Z', '2025-09-01T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-009-3', 'p-009', 'c-008', 'Flutter Mobile: avaliação prática', 8.5, 'Bom resultado, segue evoluindo',
        '2026-04-17T21:00:00Z', '2026-04-17T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-009-4', 'p-009', 'c-008', 'Flutter Mobile: projeto final', 7.9, 'Atende ao esperado, pode aprofundar',
        '2026-06-01T21:00:00Z', '2026-06-01T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-010-1', 'p-010', 'c-009', 'Carreira e Soft Skills: avaliação prática', 9.1, 'Entrega muito consistente',
        '2026-07-17T21:00:00Z', '2026-07-17T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-010-2', 'p-010', 'c-009', 'Carreira e Soft Skills: projeto final', 8.5, 'Bom resultado, segue evoluindo',
        '2026-08-31T21:00:00Z', '2026-08-31T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-010-3', 'p-010', 'c-001', 'Fundamentos de Java: exercícios', 8.8, 'Bom resultado, segue evoluindo',
        '2026-11-25T13:00:00Z', '2026-11-25T13:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-011-1', 'p-011', 'c-007', 'Docker e DevOps: avaliação prática', 8.2, 'Bom resultado, segue evoluindo',
        '2026-01-16T21:00:00Z', '2026-01-16T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-011-2', 'p-011', 'c-007', 'Docker e DevOps: projeto final', 7.6, 'Atende ao esperado, pode aprofundar',
        '2026-03-02T21:00:00Z', '2026-03-02T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-012-1', 'p-012', 'c-004', 'Lógica de Programação: avaliação prática', 7.8,
        'Atende ao esperado, pode aprofundar', '2025-04-18T21:00:00Z', '2025-04-18T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-012-2', 'p-012', 'c-004', 'Lógica de Programação: projeto final', 7.2,
        'Atende ao esperado, pode aprofundar', '2025-06-02T21:00:00Z', '2025-06-02T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-012-3', 'p-012', 'c-001', 'Fundamentos de Java: exercícios', 7.5, 'Atende ao esperado, pode aprofundar',
        '2026-11-25T13:00:00Z', '2026-11-25T13:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-013-1', 'p-013', 'c-008', 'Flutter Mobile: avaliação prática', 7.5, 'Atende ao esperado, pode aprofundar',
        '2026-04-17T21:00:00Z', '2026-04-17T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-013-2', 'p-013', 'c-008', 'Flutter Mobile: projeto final', 6.9, 'Precisa reforçar os fundamentos',
        '2026-06-01T21:00:00Z', '2026-06-01T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-014-1', 'p-014', 'c-001', 'Fundamentos de Java: exercícios', 7.8, 'Atende ao esperado, pode aprofundar',
        '2026-11-25T13:00:00Z', '2026-11-25T13:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-015-1', 'p-015', 'c-006', 'Python para Dados: avaliação prática', 7.1,
        'Atende ao esperado, pode aprofundar', '2025-10-03T21:00:00Z', '2025-10-03T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-015-2', 'p-015', 'c-006', 'Python para Dados: projeto final', 6.5, 'Precisa reforçar os fundamentos',
        '2025-11-17T21:00:00Z', '2025-11-17T21:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolutions(id, participant_id, cohort_id, activity, score, feedback, created_at, updated_at)
VALUES ('e-p-016-1', 'p-016', 'c-001', 'Fundamentos de Java: exercícios', 8.4, 'Bom resultado, segue evoluindo',
        '2026-11-25T13:00:00Z', '2026-11-25T13:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO evolution_skill_levels(evolution_id, skill_id, level)
VALUES ('e-003', 'java', 4) ON CONFLICT DO NOTHING;
INSERT INTO evolution_skill_levels(evolution_id, skill_id, level)
VALUES ('e-005', 'communication', 4) ON CONFLICT DO NOTHING;
INSERT INTO dossiers(id, participant_id, title, summary, strengths, improvements, author_name, author_job_title,
                     created_at)
VALUES ('d-004', 'p-001', 'Acompanhamento da Turma 01',
        'Boa evolução em Java desde o início da turma, com participação constante nas dinâmicas.',
        'Dedicação e trabalho em equipe.', 'Apresentar as entregas com mais segurança.', 'Marina Carvalho',
        'Tutora', '2026-12-03T13:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO dossiers(id, participant_id, title, summary, strengths, improvements, author_name, author_job_title,
                     created_at)
VALUES ('d-001', 'p-003', 'Avaliação de liderança',
        'Conduziu o projeto final da turma, dividiu as tarefas e manteve o grupo dentro do prazo.',
        'Organização, comunicação com o grupo e visão técnica.', 'Delegar mais as tarefas técnicas.', 'Marina Carvalho',
        'Tutora', '2026-11-28T13:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO dossiers(id, participant_id, title, summary, strengths, improvements, author_name, author_job_title,
                     created_at)
VALUES ('d-002', 'p-003', 'Entrevista de acompanhamento',
        'Tem interesse em vagas de liderança técnica e disponibilidade para trabalho presencial em Blumenau.', '',
        '', 'Marina Carvalho', 'Tutora', '2026-09-15T13:00:00Z') ON CONFLICT DO NOTHING;
INSERT INTO dossiers(id, participant_id, title, summary, strengths, improvements, author_name, author_job_title,
                     created_at)
VALUES ('d-003', 'p-004', 'Avaliação técnica',
        'Entregou o projeto em Flutter completo, com testes e integração com a API.',
        'Front-end, autonomia e atenção ao detalhe.', 'Aprofundar a parte de infraestrutura.', 'Marina Carvalho',
        'Tutora', '2026-11-20T13:00:00Z') ON CONFLICT DO NOTHING;
