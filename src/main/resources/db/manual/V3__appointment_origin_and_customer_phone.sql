ALTER TABLE usuarios
    ADD COLUMN telefono VARCHAR(20) NULL;

CREATE UNIQUE INDEX uq_usuarios_salon_telefono
    ON usuarios (salon_id, telefono);

ALTER TABLE citas
    ADD COLUMN origen VARCHAR(20) NULL;

UPDATE citas
SET origen = 'EN_LINEA',
    estado = CASE WHEN estado = 'RESERVADA' THEN 'PENDIENTE' ELSE estado END
WHERE origen IS NULL;

ALTER TABLE citas
    MODIFY COLUMN origen VARCHAR(20) NOT NULL;
