-- Hash de la contraseña del cliente (BCrypt: 60 caracteres; margen para otros algoritmos). Nunca texto plano.
ALTER TABLE cliente
ADD COLUMN contrasena VARCHAR(100) NOT NULL;
