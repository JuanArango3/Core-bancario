CREATE TABLE cuenta (
    numero_cuenta VARCHAR(20)    PRIMARY KEY,
    tipo          VARCHAR(20)    NOT NULL,
    saldo         NUMERIC(19, 2) NOT NULL,
    saldo_inicial NUMERIC(19, 2) NOT NULL,
    estado        VARCHAR(20)    NOT NULL,
    cliente_id    UUID           NOT NULL,
    version       BIGINT         NOT NULL DEFAULT 0
);

CREATE INDEX idx_cuenta_cliente_id ON cuenta (cliente_id);
