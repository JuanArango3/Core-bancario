package com.corebancario.cuentas;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.net.URI;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Test de punta a punta: aplicación completa (REST → caso de uso → JPA) contra Postgres y Kafka reales. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CuentaApiIT {

    @Autowired
    MockMvcTester mvc;

    @Test
    void abrirYConsultarCuenta() {
        String numeroCuenta = numeroCuentaAleatorio();

        MvcTestResult creada = abrirCuenta(numeroCuenta);
        assertThat(creada).hasStatus(HttpStatus.CREATED);

        URI location = URI.create(creada.getResponse().getHeader(HttpHeaders.LOCATION));
        assertThat(mvc.get().uri(location))
                .hasStatusOk()
                .bodyJson().extractingPath("$.numeroCuenta").isEqualTo(numeroCuenta);
    }

    @Test
    void abrirCuentaDuplicada_devuelve409() {
        String numeroCuenta = numeroCuentaAleatorio();
        assertThat(abrirCuenta(numeroCuenta)).hasStatus(HttpStatus.CREATED);

        assertThat(abrirCuenta(numeroCuenta)).hasStatus(HttpStatus.CONFLICT);
    }

    private MvcTestResult abrirCuenta(String numeroCuenta) {
        return mvc.post().uri("/api/cuentas")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"numeroCuenta": "%s", "tipo": "AHORROS", "saldoInicial": 2000, "clienteId": "%s"}
                        """.formatted(numeroCuenta, UUID.randomUUID()))
                .exchange();
    }

    private static String numeroCuentaAleatorio() {
        return UUID.randomUUID().toString().substring(0, 20);
    }
}
