package com.corebancario.cuentas;

import com.corebancario.cuentas.application.port.out.ClienteReferenciaRepositoryPort;
import com.corebancario.cuentas.domain.model.ClienteReferencia;
import com.corebancario.cuentas.domain.model.EstadoCliente;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Duration;
import java.util.UUID;
import java.util.function.Predicate;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Punta a punta: mensaje en Kafka (con el mismo formato que publica ms-clientes) → listener → caso de uso → réplica
 * en Postgres.
 * <br>
 * Todos los mensajes de un cliente usan su {@code clienteId} como clave: van a la misma partición y se procesan en
 * orden. Por eso, cuando un mensaje posterior ya se aplicó, los anteriores también se procesaron.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ReplicaClienteIT {

    @Autowired
    KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    ClienteReferenciaRepositoryPort clientes;

    @Autowired
    JdbcClient jdbcClient;

    @Value("${corebancario.eventos.topic-clientes}")
    String topic;

    @Test
    void cicloDeVidaCompleto_actualizaLaReplica() throws Exception {
        UUID clienteId = UUID.randomUUID();

        publicarClienteCreado(clienteId);
        ClienteReferencia creado = esperar(clienteId, c -> c.getEstado() == EstadoCliente.ACTIVO);
        assertThat(creado.getNombre()).isEqualTo("Nombre Prueba");

        publicarCambioDeNombre(UUID.randomUUID(), clienteId, "Nombre Prueba", "Nombre Nuevo");
        esperar(clienteId, c -> c.getNombre().equals("Nombre Nuevo"));

        publicarCambioDeEstado(UUID.randomUUID(), clienteId, "ACTIVO", "INACTIVO");
        ClienteReferencia inactivo = esperar(clienteId, c -> c.getEstado() == EstadoCliente.INACTIVO);
        assertThat(inactivo.getNombre()).isEqualTo("Nombre Nuevo");

        publicarClienteEliminado(clienteId);
        ClienteReferencia eliminado = esperar(clienteId, c -> c.getEstado() == EstadoCliente.ELIMINADO);
        assertThat(eliminado.getNombre()).isEqualTo("Nombre Nuevo");
    }

    @Test
    void eventoRepetido_noSeAplicaDosVeces() throws Exception {
        UUID clienteId = UUID.randomUUID();
        UUID aInactivo = UUID.randomUUID();

        publicarClienteCreado(clienteId);
        publicarCambioDeEstado(aInactivo, clienteId, "ACTIVO", "INACTIVO");
        publicarCambioDeEstado(UUID.randomUUID(), clienteId, "INACTIVO", "ACTIVO");
        publicarCambioDeEstado(aInactivo, clienteId, "ACTIVO", "INACTIVO"); // reentrega del primero
        publicarCambioDeNombre(UUID.randomUUID(), clienteId, "Nombre Prueba", "Nombre Nuevo");

        // El cambio de nombre es posterior a la reentrega: si ya se aplicó, la reentrega también se procesó
        ClienteReferencia cliente = esperar(clienteId, c -> c.getNombre().equals("Nombre Nuevo"));
        assertThat(cliente.getEstado()).isEqualTo(EstadoCliente.ACTIVO);
    }

    @Test
    void cambiosQueLleganDespuesDeEliminado_seIgnoranSinFallar() throws Exception {
        UUID clienteId = UUID.randomUUID();
        UUID cambioDeNombreTardio = UUID.randomUUID();
        UUID cambioDeEstadoTardio = UUID.randomUUID();

        publicarClienteCreado(clienteId);
        publicarClienteEliminado(clienteId);
        publicarCambioDeNombre(cambioDeNombreTardio, clienteId, "Nombre Prueba", "Nombre Tardio");
        publicarCambioDeEstado(cambioDeEstadoTardio, clienteId, "ACTIVO", "INACTIVO");

        // Un evento queda en evento_procesado solo si su transacción se confirmó, es decir, si se procesó sin error
        // (un fallo haría rollback y Spring Kafka lo reintentaría)
        await().atMost(Duration.ofSeconds(30))
                .until(() -> procesado(cambioDeNombreTardio) && procesado(cambioDeEstadoTardio));

        assertThat(clientes.buscarPorClienteId(clienteId)).get()
                .usingRecursiveComparison()
                .isEqualTo(ClienteReferencia.reconstruir(clienteId, "Nombre Prueba", EstadoCliente.ELIMINADO));
    }

    @Test
    void unEventoDesconocidoNoBloqueaLosSiguientes() throws Exception {
        UUID clienteId = UUID.randomUUID();

        publicar("EventoDesconocido", clienteId, "{}");
        publicarClienteCreado(clienteId);

        esperar(clienteId, c -> c.getEstado() == EstadoCliente.ACTIVO);
    }

    private void publicarClienteCreado(UUID clienteId) throws Exception {
        publicar("ClienteCreado", clienteId, """
                {"eventoId": "%s", "ocurridoEn": "2026-06-15T12:00:00Z", "clienteId": "%s",
                 "nombre": "Nombre Prueba", "estado": "ACTIVO"}
                """.formatted(UUID.randomUUID(), clienteId));
    }

    private void publicarCambioDeNombre(UUID eventoId, UUID clienteId, String anterior, String nuevo) throws Exception {
        publicar("ClienteCambioDeNombre", clienteId, """
                {"eventoId": "%s", "ocurridoEn": "2026-06-15T12:00:00Z", "clienteId": "%s",
                 "nombreAnterior": "%s", "nombreNuevo": "%s"}
                """.formatted(eventoId, clienteId, anterior, nuevo));
    }

    private void publicarCambioDeEstado(UUID eventoId, UUID clienteId, String anterior, String nuevo) throws Exception {
        publicar("ClienteCambioDeEstado", clienteId, """
                {"eventoId": "%s", "ocurridoEn": "2026-06-15T12:00:00Z", "clienteId": "%s",
                 "estadoAnterior": "%s", "estadoNuevo": "%s"}
                """.formatted(eventoId, clienteId, anterior, nuevo));
    }

    private void publicarClienteEliminado(UUID clienteId) throws Exception {
        publicar("ClienteEliminado", clienteId, """
                {"eventoId": "%s", "ocurridoEn": "2026-06-15T12:00:00Z", "clienteId": "%s"}
                """.formatted(UUID.randomUUID(), clienteId));
    }

    private void publicar(String tipo, UUID clienteId, String payload) throws Exception {
        ProducerRecord<String, String> mensaje = new ProducerRecord<>(topic, clienteId.toString(), payload);
        mensaje.headers().add("tipo-evento", tipo.getBytes(UTF_8));
        kafkaTemplate.send(mensaje).get();
    }

    private ClienteReferencia esperar(UUID clienteId, Predicate<ClienteReferencia> condicion) {
        return await()
                .atMost(Duration.ofSeconds(30))
                .until(() -> clientes.buscarPorClienteId(clienteId).orElse(null),
                        cliente -> cliente != null && condicion.test(cliente));
    }

    private boolean procesado(UUID eventoId) {
        return jdbcClient.sql("SELECT count(*) FROM evento_procesado WHERE evento_id = :eventoId")
                .param("eventoId", eventoId)
                .query(Long.class)
                .single() == 1;
    }
}
