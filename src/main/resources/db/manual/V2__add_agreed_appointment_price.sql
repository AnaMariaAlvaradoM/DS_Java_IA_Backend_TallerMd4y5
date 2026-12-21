-- Apply once to the existing MySQL database before creating appointments with the updated application.
ALTER TABLE citas
    ADD COLUMN precio_acordado DECIMAL(10, 2) NULL;

UPDATE citas c
JOIN servicios s ON s.id = c.servicio_id
SET c.precio_acordado = s.precio
WHERE c.precio_acordado IS NULL;

ALTER TABLE citas
    MODIFY COLUMN precio_acordado DECIMAL(10, 2) NOT NULL;
