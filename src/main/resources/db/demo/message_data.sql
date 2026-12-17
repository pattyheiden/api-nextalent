INSERT INTO messages(sender_id, recipient_id, text, created_at, read_at)
SELECT m.sender_id, m.recipient_id, m.text, date_trunc('second', now()) - m.minutes_ago * INTERVAL '1 minute',
       CASE WHEN m.seen THEN date_trunc('second', now()) - m.minutes_ago * INTERVAL '1 minute' END
FROM (VALUES (1, 'u-002', 'u-001', 'Oi, Marina! Como o Alex está indo na turma?', 95, TRUE),
             (2, 'u-001', 'u-002', 'Oi, Rafael! Muito bem, evoluiu bastante em SQL.', 90, TRUE),
             (3, 'u-002', 'u-001', 'Ótimo. Vou analisar o perfil para a vaga.', 88, TRUE),
             (4, 'u-001', 'u-002', 'Se precisar, participo da entrevista.', 40, FALSE),
             (5, 'u-003', 'u-002', 'Rafael, podemos alinhar as reservas amanhã?', 25, FALSE))
         AS m(position, sender_id, recipient_id, text, minutes_ago, seen)
         JOIN users s ON s.id = m.sender_id
         JOIN users r ON r.id = m.recipient_id
ORDER BY m.position;
