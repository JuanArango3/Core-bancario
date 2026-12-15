CREATE TABLE movimiento (
    id               UUID PRIMARY KEY,
    numero_cuenta    VARCHAR(20) NOT NULL REFERENCES cuenta (numero_cuenta),
    fecha            TIMESTAMP WITH TIME ZONE NOT NULL,
    movimiento       NUMERIC(19,2) NOT NULL,
    saldo_inicial    NUMERIC(19,2) NOT NULL,
    saldo_disponible NUMERIC(19,2) NOT NULL
);
CREATE INDEX idx_movimiento_cuenta_fecha ON movimiento (numero_cuenta, fecha);