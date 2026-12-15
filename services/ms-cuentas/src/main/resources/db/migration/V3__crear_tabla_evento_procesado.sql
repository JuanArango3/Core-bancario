-- Idempotencia de los consumidores: Kafka entrega al menos una vez, asi que un evento puede llegar repetido.
-- Se inserta su evento_id en la misma transaccion que su efecto; si ya estaba, el evento se ignora.
CREATE TABLE evento_procesado (
    evento_id    UUID                     PRIMARY KEY,
    procesado_en TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);
