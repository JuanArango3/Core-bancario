-- Hash de la contraseña del cliente (BCrypt: 60 caracteres; margen para otros algoritmos). Nunca texto plano.


ALTER TABLE cliente
ADD COLUMN contrasena VARCHAR(100);

-- Asigna una contraseña por defecto a los clientes existentes: '1111' codificada con BCrypt (coste 10).
UPDATE cliente
SET contrasena = '$2a$10$6n1UHvCZVLhl5Ck.NripOOAHzOnDCTBmiCbZNopgXKdP.D14irR2G'
WHERE contrasena IS NULL;

-- Ya con todos los valores asignados, hacerla obligatoria.
ALTER TABLE cliente
ALTER COLUMN contrasena SET NOT NULL;
