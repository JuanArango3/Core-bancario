package com.corebancario.clientes.infrastructure.adapter.in.rest;

import com.corebancario.clientes.application.port.in.*;
import com.corebancario.clientes.domain.exception.ClienteNoEncontradoException;
import com.corebancario.clientes.domain.model.Cliente;
import com.corebancario.clientes.domain.model.EstadoCliente;
import com.corebancario.clientes.domain.model.GeneroPersona;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;

@WebMvcTest(ClienteController.class)
class ClienteControllerTest {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    CrearClienteUseCase crearClienteUseCase;

    @MockitoBean
    ConsultarClienteUseCase consultarClienteUseCase;

    @MockitoBean
    ActualizarDatosPersonalesUseCase actualizarDatosPersonalesUseCase;

    @MockitoBean
    CambiarEstadoClienteUseCase cambiarEstadoClienteUseCase;

    @MockitoBean
    EliminarClienteUseCase eliminarClienteUseCase;

    @Test
    void crear_devuelve201ConLocation() {
        UUID id = UUID.randomUUID();
        given(crearClienteUseCase.crear(any()))
                .willReturn(Cliente.reconstruir(id, "ID-0001", "Nombre Prueba", GeneroPersona.FEMENINO,
                        LocalDate.of(1990, 5, 20), "Calle Ejemplo 123", "555-0100", EstadoCliente.ACTIVO, null));

        assertThat(mvc.post().uri("/api/clientes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(clienteJson("ID-0001", "1990-05-20")))
                .hasStatus(HttpStatus.CREATED)
                .hasHeader(HttpHeaders.LOCATION, "http://localhost/api/clientes/" + id)
                .bodyJson()
                .satisfies(json -> {
                    json.assertThat().extractingPath("$.estado").isEqualTo("ACTIVO");
                    json.assertThat().extractingPath("$.genero").isEqualTo("FEMENINO");
                    json.assertThat().extractingPath("$.fechaNacimiento").isEqualTo("1990-05-20");
                });
    }

    @Test
    void crear_conDatosInvalidos_devuelve400() {
        assertThat(mvc.post().uri("/api/clientes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(clienteJson("", "1990-05-20")))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void crear_conFechaNacimientoFutura_devuelve400() {
        assertThat(mvc.post().uri("/api/clientes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(clienteJson("ID-0001", LocalDate.now().plusDays(1).toString())))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void consultar_inexistente_devuelve404ComoProblemDetail() {
        UUID id = UUID.randomUUID();
        given(consultarClienteUseCase.consultarPorClienteId(id)).willThrow(new ClienteNoEncontradoException(id));

        assertThat(mvc.get().uri("/api/clientes/{clienteId}", id))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson().extractingPath("$.title").isEqualTo("Recurso no encontrado");
    }

    @Test
    void eliminar_inexistente_devuelve404ComoProblemDetail() {
        UUID id = UUID.randomUUID();
        willThrow(new ClienteNoEncontradoException(id)).given(eliminarClienteUseCase).eliminarCliente(id);

        assertThat(mvc.delete().uri("/api/clientes/{clienteId}", id))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson().extractingPath("$.title").isEqualTo("Recurso no encontrado");
    }

    @Test
    void eliminar_idempotente_devuelve204() {
        UUID id = UUID.randomUUID();
        given(consultarClienteUseCase.consultarPorClienteId(id))
                .willReturn(Cliente.reconstruir(id, "ID-0001", "Nombre Prueba", GeneroPersona.FEMENINO,
                        LocalDate.of(1990, 5, 20), "Calle Ejemplo 123", "555-0100", EstadoCliente.ELIMINADO, null));

        assertThat(mvc.delete().uri("/api/clientes/{clienteId}", id))
                .hasStatus(HttpStatus.NO_CONTENT);
    }

    private static String clienteJson(String identificacion, String fechaNacimiento) {
        return """
                {"identificacion": "%s", "nombre": "Nombre Prueba", "genero": "FEMENINO",
                 "fechaNacimiento": "%s", "direccion": "Calle Ejemplo 123", "telefono": "555-0100"}
                """.formatted(identificacion, fechaNacimiento);
    }
}
