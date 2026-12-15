package com.corebancario.cuentas;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.net.URI;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test de punta a punta: aplicación completa (REST → caso de uso → JPA y cliente HTTP) contra Postgres y Kafka reales
 * y un ms-clientes falso que responde por HTTP.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CuentaApiIT {

    static final MsClientesFalso msClientes = new MsClientesFalso();

    @DynamicPropertySource
    static void msClientes(DynamicPropertyRegistry registry) {
        registry.add("corebancario.clientes.url", msClientes::url);
    }

    @AfterAll
    static void detenerMsClientes() {
        msClientes.close();
    }

    @Autowired
    MockMvcTester mvc;

    @Test
    void abrirYConsultarCuenta() {
        UUID clienteId = clienteConEstado("ACTIVO");
        String numeroCuenta = numeroCuentaAleatorio();

        MvcTestResult creada = abrirCuenta(numeroCuenta, clienteId);
        assertThat(creada).hasStatus(HttpStatus.CREATED);

        URI location = URI.create(creada.getResponse().getHeader(HttpHeaders.LOCATION));
        assertThat(mvc.get().uri(location))
                .hasStatusOk()
                .bodyJson().extractingPath("$.numeroCuenta").isEqualTo(numeroCuenta);
    }

    @Test
    void abrirCuentaDuplicada_devuelve409() {
        UUID clienteId = clienteConEstado("ACTIVO");
        String numeroCuenta = numeroCuentaAleatorio();
        assertThat(abrirCuenta(numeroCuenta, clienteId)).hasStatus(HttpStatus.CREATED);

        assertThat(abrirCuenta(numeroCuenta, clienteId)).hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    void abrirCuentaAClienteNoActivo_devuelve422() {
        assertThat(abrirCuenta(numeroCuentaAleatorio(), clienteConEstado("INACTIVO")))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(abrirCuenta(numeroCuentaAleatorio(), clienteConEstado("ELIMINADO")))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
    }

    @Test
    void abrirCuentaAClienteInexistente_devuelve422() {
        assertThat(abrirCuenta(numeroCuentaAleatorio(), UUID.randomUUID()))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson().extractingPath("$.detail").asString().contains("No existe");
    }

    @Test
    void abrirCuentaConMsClientesFallando_devuelve503() {
        UUID clienteId = UUID.randomUUID();
        msClientes.conError(clienteId, 500);

        assertThat(abrirCuenta(numeroCuentaAleatorio(), clienteId))
                .hasStatus(HttpStatus.SERVICE_UNAVAILABLE)
                .bodyJson().extractingPath("$.title").isEqualTo("Servicio no disponible");
    }

    private static UUID clienteConEstado(String estado) {
        UUID clienteId = UUID.randomUUID();
        msClientes.conCliente(clienteId, estado);
        return clienteId;
    }

    private MvcTestResult abrirCuenta(String numeroCuenta, UUID clienteId) {
        return mvc.post().uri("/api/cuentas")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"numeroCuenta": "%s", "tipo": "AHORROS", "saldoInicial": 2000, "clienteId": "%s"}
                        """.formatted(numeroCuenta, clienteId))
                .exchange();
    }

    private static String numeroCuentaAleatorio() {
        return UUID.randomUUID().toString().substring(0, 20);
    }
}
