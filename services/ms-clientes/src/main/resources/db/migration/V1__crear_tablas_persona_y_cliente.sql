CREATE TABLE persona (
    identificacion   VARCHAR(20)  PRIMARY KEY,
    nombre           VARCHAR(100) NOT NULL,
    genero           VARCHAR(20)  NOT NULL,
    fecha_nacimiento DATE         NOT NULL,
    direccion        VARCHAR(200) NOT NULL,
    telefono         VARCHAR(20)  NOT NULL,
    version          BIGINT       NOT NULL DEFAULT 0
);

CREATE TABLE cliente (
    identificacion VARCHAR(20) PRIMARY KEY,
    -- Identificador publico del cliente (URLs, referencias desde otros servicios)
    cliente_id     UUID        NOT NULL,
    estado         VARCHAR(20) NOT NULL,
    CONSTRAINT uk_cliente_cliente_id UNIQUE (cliente_id),
    CONSTRAINT fk_cliente_persona FOREIGN KEY (identificacion) REFERENCES persona (identificacion)
);
