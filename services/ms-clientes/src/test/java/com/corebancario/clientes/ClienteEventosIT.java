package com.corebancario.clientes;

import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/** Punta a punta: petición REST → fila en outbox → OutboxRelay → mensaje en Kafka. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ClienteEventosIT {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    ConsumerFactory<String, String> consumerFactory;

    @Value("${corebancario.eventos.topic-clientes}")
    String topic;

    @Test
    void crearCliente_publicaClienteCreadoEnKafka() {
        String clienteId = crearCliente();

        ConsumerRecord<String, String> mensaje = esperarMensajes(clienteId, 1).getFirst();

        assertThat(header(mensaje, "tipo-evento")).isEqualTo("ClienteCreado");
        assertThat(header(mensaje, "evento-id")).isNotBlank();

        DocumentContext payload = JsonPath.parse(mensaje.value());
        assertThat(payload.read("$.eventoId", String.class)).isEqualTo(header(mensaje, "evento-id"));
        assertThat(payload.read("$.clienteId", String.class)).isEqualTo(clienteId);
        assertThat(payload.read("$.nombre", String.class)).isEqualTo("Nombre Prueba");
        assertThat(payload.read("$.estado", String.class)).isEqualTo("ACTIVO");
        assertThat(payload.read("$", Map.class)).doesNotContainKey("identificacion");
    }

    @Test
    void actualizarNombre_publicaClienteCambioDeNombreDespuesDeClienteCreado() {
        String clienteId = crearCliente();

        assertThat(mvc.put().uri("/api/clientes/" + clienteId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nombre": "Nombre Actualizado", "genero": "FEMENINO",
                         "fechaNacimiento": "1990-05-20", "direccion": "Calle Ejemplo 123", "telefono": "555-0100", "contrasena": "1234"}
                        """))
                .hasStatusOk();

        // Misma clave (clienteId) → misma partición → los consumidores los reciben en el orden en que ocurrieron
        List<ConsumerRecord<String, String>> mensajes = esperarMensajes(clienteId, 2);
        assertThat(mensajes).extracting(m -> header(m, "tipo-evento"))
                .containsExactly("ClienteCreado", "ClienteCambioDeNombre");

        DocumentContext payload = JsonPath.parse(mensajes.get(1).value());
        assertThat(payload.read("$.clienteId", String.class)).isEqualTo(clienteId);
        assertThat(payload.read("$.nombreAnterior", String.class)).isEqualTo("Nombre Prueba");
        assertThat(payload.read("$.nombreNuevo", String.class)).isEqualTo("Nombre Actualizado");
    }

    @Test
    void eliminarCliente_publicaClienteEliminado() {
        String clienteId = crearCliente();

        assertThat(mvc.delete().uri("/api/clientes/" + clienteId)).hasStatus(HttpStatus.NO_CONTENT);

        List<ConsumerRecord<String, String>> mensajes = esperarMensajes(clienteId, 2);
        assertThat(mensajes).extracting(m -> header(m, "tipo-evento"))
                .containsExactly("ClienteCreado", "ClienteEliminado");

        DocumentContext payload = JsonPath.parse(mensajes.get(1).value());
        assertThat(payload.read("$.eventoId", String.class)).isEqualTo(header(mensajes.get(1), "evento-id"));
        assertThat(payload.read("$.clienteId", String.class)).isEqualTo(clienteId);
        assertThat(payload.read("$.ocurridoEn", String.class)).isNotBlank();
    }

    private String crearCliente() {
        MvcTestResult creado = mvc.post().uri("/api/clientes")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"identificacion": "%s", "nombre": "Nombre Prueba", "genero": "FEMENINO",
                         "fechaNacimiento": "1990-05-20", "direccion": "Calle Ejemplo 123", "telefono": "555-0100", "contrasena": "1234"}
                        """.formatted(UUID.randomUUID().toString().substring(0, 20)))
                .exchange();
        assertThat(creado).hasStatus(HttpStatus.CREATED);
        String location = creado.getResponse().getHeader(HttpHeaders.LOCATION);
        return location.substring(location.lastIndexOf('/') + 1);
    }

    /**
     * Espera a que lleguen al menos {@code cantidad} mensajes con la clave dada y los devuelve en orden de llegada.
     * El topic es compartido por todos los tests: se lee desde el principio y se filtra por clave.
     */
    private List<ConsumerRecord<String, String>> esperarMensajes(String clave, int cantidad) {
        // Grupo propio y aleatorio: este consumidor lee el topic completo sin afectar a otros
        try (Consumer<String, String> consumer = consumerFactory.createConsumer("test-" + UUID.randomUUID(), null)) {
            consumer.subscribe(List.of(topic));
            List<ConsumerRecord<String, String>> recibidos = new ArrayList<>();
            return await()
                    .atMost(Duration.ofSeconds(30))
                    .pollInSameThread() // KafkaConsumer no es thread-safe
                    .until(() -> {
                        consumer.poll(Duration.ofMillis(500)).forEach(r -> {
                            if (clave.equals(r.key())) {
                                recibidos.add(r);
                            }
                        });
                        return List.copyOf(recibidos);
                    }, lista -> lista.size() >= cantidad);
        }
    }

    private static String header(ConsumerRecord<String, String> mensaje, String nombre) {
        Header header = mensaje.headers().lastHeader(nombre);
        return header == null ? null : new String(header.value(), StandardCharsets.UTF_8);
    }
}
