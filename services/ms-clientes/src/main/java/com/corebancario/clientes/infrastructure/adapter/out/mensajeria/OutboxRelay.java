package com.corebancario.clientes.infrastructure.adapter.out.mensajeria;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static java.nio.charset.StandardCharsets.UTF_8;

/**
 * Lee periódicamente los eventos pendientes de {@code outbox_evento}, los envía a Kafka y los marca como publicados.
 * <br>
 * Garantía: <b>al menos una vez</b>. Si Kafka recibe un mensaje pero el UPDATE no llega a confirmarse, el mensaje
 * se reenvía en la siguiente pasada; los consumidores deben descartar duplicados por {@code eventoId}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class OutboxRelay {

    static final String HEADER_TIPO_EVENTO = "tipo-evento";
    static final String HEADER_EVENTO_ID = "evento-id";

    private static final int TAMANIO_LOTE = 100;
    private static final long TIMEOUT_ENVIO_SEGUNDOS = 10;

    private final JdbcClient jdbcClient;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final Clock reloj;

    @Scheduled(fixedDelayString = "${corebancario.outbox.intervalo-ms}")
    @Transactional
    public void publicarPendientes() {
        // FOR UPDATE SKIP LOCKED: si hay varias réplicas del servicio, cada una toma filas distintas
        List<EventoPendiente> pendientes = jdbcClient.sql("""
                        SELECT evento_id, topic, clave, tipo, payload::text AS payload
                        FROM outbox_evento
                        WHERE publicado_en IS NULL
                        ORDER BY secuencia
                        LIMIT :lote
                        FOR UPDATE SKIP LOCKED
                        """)
                .param("lote", TAMANIO_LOTE)
                .query(EventoPendiente.class)
                .list();

        List<UUID> publicados = new ArrayList<>();
        for (EventoPendiente evento : pendientes) {
            try {
                enviar(evento);
                publicados.add(evento.eventoId());
            } catch (Exception e) {
                // Evita adelantar eventos dentro del lote actual
                // Entre diferentes réplicas no se garantiza el orden
                log.warn("No se pudo publicar el evento {} ({}); se reintentará", evento.eventoId(), evento.tipo(), e);
                break;
            }
        }

        if (!publicados.isEmpty()) {
            jdbcClient.sql("UPDATE outbox_evento SET publicado_en = :ahora WHERE evento_id IN (:ids)")
                    .param("ahora", OffsetDateTime.now(reloj))
                    .param("ids", publicados)
                    .update();
        }
    }

    private void enviar(EventoPendiente evento) throws Exception {
        ProducerRecord<String, String> mensaje = new ProducerRecord<>(evento.topic(), evento.clave(), evento.payload());
        mensaje.headers()
                .add(HEADER_TIPO_EVENTO, evento.tipo().getBytes(UTF_8))
                .add(HEADER_EVENTO_ID, evento.eventoId().toString().getBytes(UTF_8));
        // send() es asíncrono; se espera la confirmación del broker antes de marcar el evento como publicado
        kafkaTemplate.send(mensaje).get(TIMEOUT_ENVIO_SEGUNDOS, TimeUnit.SECONDS);
    }

    record EventoPendiente(UUID eventoId, String topic, String clave, String tipo, String payload) {
    }
}
