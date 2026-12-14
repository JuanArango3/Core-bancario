package com.corebancario.clientes;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.net.URI;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ClienteApiIT {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Test
    void crearYConsultarCliente() {
        String identificacion = identificacionAleatoria();

        MvcTestResult creado = crearCliente(identificacion);
        assertThat(creado).hasStatus(HttpStatus.CREATED);

        URI location = URI.create(creado.getResponse().getHeader(HttpHeaders.LOCATION));
        assertThat(mvc.get().uri(location))
                .hasStatusOk()
                .bodyJson().extractingPath("$.identificacion").isEqualTo(identificacion);
    }

    @Test
    void contrasena_seGuardaHasheadaYNoSeDevuelve() {
        MvcTestResult creado = crearCliente(identificacionAleatoria());
        assertThat(creado).hasStatus(HttpStatus.CREATED);
        assertThat(creado).bodyJson().doesNotHavePath("$.contrasena");

        URI location = URI.create(creado.getResponse().getHeader(HttpHeaders.LOCATION));
        assertThat(mvc.get().uri(location)).hasStatusOk().bodyJson().doesNotHavePath("$.contrasena");
        assertThat(passwordEncoder.matches("1234", contrasenaGuardada(location))).isTrue();

        assertThat(mvc.put().uri(location)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nombre": "Nombre Prueba", "genero": "FEMENINO", "fechaNacimiento": "1990-05-20",
                         "direccion": "Calle Ejemplo 123", "telefono": "555-0100", "contrasena": "5678"}
                        """))
                .hasStatusOk()
                .bodyJson().doesNotHavePath("$.contrasena");
        String hash = contrasenaGuardada(location);
        assertThat(hash).isNotEqualTo("5678");
        assertThat(passwordEncoder.matches("5678", hash)).isTrue();
        assertThat(passwordEncoder.matches("1234", hash)).isFalse();
    }

    @Test
    void crearClienteDuplicado_devuelve409() {
        String identificacion = identificacionAleatoria();
        assertThat(crearCliente(identificacion)).hasStatus(HttpStatus.CREATED);

        assertThat(crearCliente(identificacion)).hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    void consultarClienteNoExistente_devuelve404() {
        UUID id = UUID.randomUUID();
        assertThat(mvc.get().uri("/api/clientes/" + id)).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void actualizarCliente_devuelve200() {
        String identificacion = identificacionAleatoria();
        MvcTestResult creado = crearCliente(identificacion);
        assertThat(creado).hasStatus(HttpStatus.CREATED);

        URI location = URI.create(creado.getResponse().getHeader(HttpHeaders.LOCATION));
        assertThat(mvc.put().uri(location)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nombre": "Nombre Actualizado", "genero": "MASCULINO",
                         "fechaNacimiento": "1990-05-20", "direccion": "Calle Actualizada 456", "telefono": "555-0200", "contrasena": "1234"}
                        """))
                .hasStatusOk()
                .bodyJson().extractingPath("$.nombre").isEqualTo("Nombre Actualizado");
    }

    @Test
    void eliminarCliente_devuelve204() {
        String identificacion = identificacionAleatoria();
        MvcTestResult creado = crearCliente(identificacion);
        assertThat(creado).hasStatus(HttpStatus.CREATED);

        URI location = URI.create(creado.getResponse().getHeader(HttpHeaders.LOCATION));
        assertThat(mvc.delete().uri(location)).hasStatus(HttpStatus.NO_CONTENT);
    }

    @Test
    void eliminarCliente_consultarDespues_devuelve200() {
        String identificacion = identificacionAleatoria();
        MvcTestResult creado = crearCliente(identificacion);
        assertThat(creado).hasStatus(HttpStatus.CREATED);

        URI location = URI.create(creado.getResponse().getHeader(HttpHeaders.LOCATION));
        assertThat(mvc.delete().uri(location)).hasStatus(HttpStatus.NO_CONTENT);

        assertThat(mvc.get().uri(location))
                .hasStatusOk()
                .bodyJson().extractingPath("$.estado").isEqualTo("ELIMINADO");
    }

    private MvcTestResult crearCliente(String identificacion) {
        return mvc.post().uri("/api/clientes")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"identificacion": "%s", "nombre": "Nombre Prueba", "genero": "FEMENINO",
                         "fechaNacimiento": "1990-05-20", "direccion": "Calle Ejemplo 123", "telefono": "555-0100", "contrasena": "1234"}
                        """.formatted(identificacion))
                .exchange();
    }

    private String contrasenaGuardada(URI location) {
        String clienteId = location.getPath().substring(location.getPath().lastIndexOf('/') + 1);
        return jdbcTemplate.queryForObject("SELECT contrasena FROM cliente WHERE cliente_id = ?", String.class,
                UUID.fromString(clienteId));
    }

    private static String identificacionAleatoria() {
        return UUID.randomUUID().toString().substring(0, 20);
    }
}
