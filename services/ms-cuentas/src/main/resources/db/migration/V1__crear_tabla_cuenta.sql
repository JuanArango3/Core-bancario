CREATE TABLE cuenta (
    -- Identificador de la cuenta: lo asigna el negocio (no la base de datos) y no cambia
    numero_cuenta VARCHAR(20)    PRIMARY KEY,
    tipo          VARCHAR(20)    NOT NULL,
    saldo         NUMERIC(19, 2) NOT NULL,
    estado        VARCHAR(20)    NOT NULL,
    -- Referencia a ms-clientes. Vive en otra base de datos (database-per-service): no puede haber FK.
    cliente_id    UUID           NOT NULL,
    version       BIGINT         NOT NULL DEFAULT 0
);

CREATE INDEX idx_cuenta_cliente_id ON cuenta (cliente_id);
