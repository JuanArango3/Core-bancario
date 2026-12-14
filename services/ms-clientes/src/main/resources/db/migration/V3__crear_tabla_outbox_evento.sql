-- Transactional outbox: los eventos se insertan en la misma transaccion que el cambio de negocio
-- y un proceso aparte (OutboxRelay) los envia a Kafka.
CREATE TABLE outbox_evento (
    evento_id    UUID                     PRIMARY KEY,
    -- Orden de insercion: los eventos se envian en este orden
    secuencia    BIGINT                   GENERATED ALWAYS AS IDENTITY,
    topic        VARCHAR(255)             NOT NULL,
    clave        VARCHAR(255)             NOT NULL,
    tipo         VARCHAR(100)             NOT NULL,
    payload      JSONB                    NOT NULL,
    ocurrido_en  TIMESTAMP WITH TIME ZONE NOT NULL,
    publicado_en TIMESTAMP WITH TIME ZONE NULL,
    CONSTRAINT uk_outbox_evento_secuencia UNIQUE (secuencia)
);

CREATE INDEX idx_outbox_evento_pendientes ON outbox_evento (secuencia) WHERE publicado_en IS NULL;
