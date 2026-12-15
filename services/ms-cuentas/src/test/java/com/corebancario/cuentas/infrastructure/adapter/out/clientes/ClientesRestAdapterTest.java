package com.corebancario.cuentas.infrastructure.adapter.out.clientes;

import com.corebancario.cuentas.MsClientesFalso;
import com.corebancario.cuentas.application.port.out.ClientesNoDisponibleException;
import com.corebancario.cuentas.domain.model.EstadoCliente;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.net.ServerSocket;
import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Adaptador real (RestClient + timeouts) contra un ms-clientes falso por HTTP. Sin Spring ni Docker. */
class ClientesRestAdapterTest {

    private static final Duration TIMEOUT_LECTURA = Duration.ofMillis(500);
    private static final UUID CLIENTE_ID = UUID.randomUUID();

    MsClientesFalso msClientes;
    ClientesRestAdapter adapter;

    @BeforeEach
    void setUp() {
        msClientes = new MsClientesFalso();
        adapter = adapterHacia(msClientes.url());
    }

    @AfterEach
    void tearDown() {
        msClientes.close();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ACTIVO", "INACTIVO", "ELIMINADO"})
    void devuelveElEstadoDelCliente(String estado) {
        msClientes.conCliente(CLIENTE_ID, estado);

        assertThat(adapter.consultarEstado(CLIENTE_ID)).contains(EstadoCliente.valueOf(estado));
    }

    @Test
    void clienteInexistente_devuelveVacio() {
        assertThat(adapter.consultarEstado(CLIENTE_ID)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {500, 503, 400})
    void respuestaDeError_noDisponible(int status) {
        msClientes.conError(CLIENTE_ID, status);

        assertThatThrownBy(() -> adapter.consultarEstado(CLIENTE_ID)).isInstanceOf(ClientesNoDisponibleException.class);
    }

    @Test
    void respuestaSinEstado_noDisponible() {
        msClientes.conRespuesta(CLIENTE_ID, "{\"clienteId\": \"%s\"}".formatted(CLIENTE_ID));

        assertThatThrownBy(() -> adapter.consultarEstado(CLIENTE_ID)).isInstanceOf(ClientesNoDisponibleException.class);
    }

    @Test
    void estadoDesconocido_noDisponible() {
        msClientes.conCliente(CLIENTE_ID, "SUSPENDIDO");

        assertThatThrownBy(() -> adapter.consultarEstado(CLIENTE_ID)).isInstanceOf(ClientesNoDisponibleException.class);
    }

    @Test
    void cuerpoIlegible_noDisponible() {
        msClientes.conRespuesta(CLIENTE_ID, "esto no es JSON");

        assertThatThrownBy(() -> adapter.consultarEstado(CLIENTE_ID)).isInstanceOf(ClientesNoDisponibleException.class);
    }

    @Test
    void respuestaLenta_seCortaPorTimeout() {
        msClientes.conDemora(CLIENTE_ID, Duration.ofSeconds(5));

        long inicio = System.nanoTime();
        assertThatThrownBy(() -> adapter.consultarEstado(CLIENTE_ID)).isInstanceOf(ClientesNoDisponibleException.class);
        assertThat(Duration.ofNanos(System.nanoTime() - inicio)).isLessThan(Duration.ofSeconds(3));
    }

    @Test
    void sinServidor_noDisponible() throws IOException {
        int puertoLibre;
        try (ServerSocket socket = new ServerSocket(0)) {
            puertoLibre = socket.getLocalPort();
        }
        ClientesRestAdapter sinServidor = adapterHacia("http://localhost:" + puertoLibre);

        assertThatThrownBy(() -> sinServidor.consultarEstado(CLIENTE_ID)).isInstanceOf(ClientesNoDisponibleException.class);
    }

    private static ClientesRestAdapter adapterHacia(String url) {
        return new ClientesRestAdapter(new ClientesProperties(url, Duration.ofMillis(500), TIMEOUT_LECTURA));
    }
}
