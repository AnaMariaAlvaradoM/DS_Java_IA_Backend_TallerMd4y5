ALTER TABLE salones
    ADD COLUMN slug VARCHAR(120) NULL,
    ADD COLUMN plan VARCHAR(20) NOT NULL DEFAULT 'GRATIS',
    ADD COLUMN creditos_ia INT NOT NULL DEFAULT 10,
    ADD COLUMN intervalo_agenda_minutos INT NOT NULL DEFAULT 30;

UPDATE salones
SET slug = CONCAT('salon-', id)
WHERE slug IS NULL;

ALTER TABLE salones
    MODIFY COLUMN slug VARCHAR(120) NOT NULL,
    ADD CONSTRAINT uq_salones_slug UNIQUE (slug);

CREATE UNIQUE INDEX uq_usuarios_email_lower
    ON usuarios ((LOWER(email)));
