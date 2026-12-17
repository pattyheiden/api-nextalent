ALTER TABLE vacancies
    ADD COLUMN number INTEGER;
UPDATE vacancies v
SET number = n.number
FROM (SELECT id, 1000 + row_number() OVER (ORDER BY created_at, id) AS number FROM vacancies) n
WHERE n.id = v.id;
ALTER TABLE vacancies
    ALTER COLUMN number SET NOT NULL,
    ADD CONSTRAINT ck_vacancy_number CHECK (number BETWEEN 1 AND 999999),
    ADD CONSTRAINT uq_vacancy_number UNIQUE (number);
