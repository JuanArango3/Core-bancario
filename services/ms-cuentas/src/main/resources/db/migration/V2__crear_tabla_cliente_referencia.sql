CREATE TABLE cliente_referencia (
    cliente_id UUID         PRIMARY KEY,
    nombre     VARCHAR(100) NOT NULL,
    estado     VARCHAR(20)  NOT NULL,
    version    BIGINT       NOT NULL DEFAULT 0
);
