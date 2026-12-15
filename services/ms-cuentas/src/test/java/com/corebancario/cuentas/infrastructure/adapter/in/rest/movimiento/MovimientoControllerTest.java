package com.corebancario.cuentas.infrastructure.adapter.in.rest.movimiento;

import com.corebancario.cuentas.application.port.in.movimiento.ConsultarMovimientoUseCase;
import com.corebancario.cuentas.application.port.in.movimiento.RegistrarMovimientoCommand;
import com.corebancario.cuentas.application.port.in.movimiento.RegistrarMovimientoUseCase;
import com.corebancario.cuentas.domain.exception.CuentaNoEncontradaException;
import com.corebancario.cuentas.domain.exception.MovimientoNoEncontradoException;
import com.corebancario.cuentas.domain.exception.SaldoNoDisponibleException;
import com.corebancario.cuentas.domain.model.Movimiento;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/** Test de slice: solo levanta la capa web; los casos de uso son mocks. No necesita Docker. */
@WebMvcTest(MovimientoController.class)
class MovimientoControllerTest {

    private static final Instant FECHA = Instant.parse("2026-01-15T15:30:00Z");

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    ConsultarMovimientoUseCase consultarMovimientoUseCase;

    @MockitoBean
    RegistrarMovimientoUseCase registrarMovimientoUseCase;

    @Test
    void registrar_devuelve201ConLocationYElMovimiento() {
        Movimiento movimiento = movimiento("600.00", "100.00", "700.00");
        given(registrarMovimientoUseCase.registrarMovimiento(any())).willReturn(movimiento);

        assertThat(mvc.post().uri("/api/movimientos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(movimientoJson("\"CTA-0001\"", "600")))
                .hasStatus(HttpStatus.CREATED)
                .hasHeader(HttpHeaders.LOCATION, "http://localhost/api/movimientos/" + movimiento.getId())
                .bodyJson()
                .hasPathSatisfying("$.movimientoId", id -> id.assertThat().isEqualTo(movimiento.getId().toString()))
                .hasPathSatisfying("$.numeroCuenta", n -> n.assertThat().isEqualTo("CTA-0001"))
                .hasPathSatisfying("$.tipo", t -> t.assertThat().isEqualTo("DEPOSITO"))
                .hasPathSatisfying("$.saldoInicial", s -> s.assertThat().isEqualTo(100.00))
                .hasPathSatisfying("$.saldoDisponible", s -> s.assertThat().isEqualTo(700.00));
    }

    @Test
    void registrar_pasaElMontoConSignoAlCasoDeUso() {
        given(registrarMovimientoUseCase.registrarMovimiento(any())).willReturn(movimiento("-575.00", "2000.00", "1425.00"));

        assertThat(mvc.post().uri("/api/movimientos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(movimientoJson("\"CTA-0001\"", "-575")))
                .hasStatus(HttpStatus.CREATED)
                .bodyJson().extractingPath("$.tipo").isEqualTo("RETIRO");

        ArgumentCaptor<RegistrarMovimientoCommand> command = ArgumentCaptor.forClass(RegistrarMovimientoCommand.class);
        verify(registrarMovimientoUseCase).registrarMovimiento(command.capture());
        assertThat(command.getValue().numeroCuenta()).isEqualTo("CTA-0001");
        assertThat(command.getValue().monto()).isEqualByComparingTo("-575");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            """
            {"monto": 10}""",
            """
            {"numeroCuenta": " ", "monto": 10}""",
            """
            {"numeroCuenta": "CTA-000000000000000001", "monto": 10}""",
            """
            {"numeroCuenta": "CTA-0001"}""",
            """
            {"numeroCuenta": "CTA-0001", "monto": 10.001}"""
    })
    void registrar_conDatosInvalidos_devuelve400SinLlamarAlCasoDeUso(String json) {
        assertThat(mvc.post().uri("/api/movimientos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(registrarMovimientoUseCase);
    }

    @Test
    void registrar_sinSaldo_devuelve422ConElMensajeDelEnunciado() {
        given(registrarMovimientoUseCase.registrarMovimiento(any())).willThrow(new SaldoNoDisponibleException());

        assertThat(mvc.post().uri("/api/movimientos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(movimientoJson("\"CTA-0001\"", "-5000")))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson().extractingPath("$.detail").isEqualTo("Saldo no disponible");
    }

    @Test
    void registrar_enCuentaInexistente_devuelve404() {
        given(registrarMovimientoUseCase.registrarMovimiento(any())).willThrow(new CuentaNoEncontradaException("CTA-9999"));

        assertThat(mvc.post().uri("/api/movimientos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(movimientoJson("\"CTA-9999\"", "10")))
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void registrar_conModificacionConcurrente_devuelve409() {
        given(registrarMovimientoUseCase.registrarMovimiento(any()))
                .willThrow(new OptimisticLockingFailureException("Row was updated or deleted by another transaction"));

        assertThat(mvc.post().uri("/api/movimientos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(movimientoJson("\"CTA-0001\"", "10")))
                .hasStatus(HttpStatus.CONFLICT)
                .bodyJson()
                .hasPathSatisfying("$.title", t -> t.assertThat().isEqualTo("Modificación concurrente"))
                .hasPathSatisfying("$.detail", d -> d.assertThat().asString()
                        .contains("Intente de nuevo")
                        .doesNotContain("Row was updated"));
    }

    @Test
    void consultar_devuelveElMovimiento() {
        Movimiento movimiento = movimiento("600.00", "100.00", "700.00");
        given(consultarMovimientoUseCase.consultarPorId(movimiento.getId())).willReturn(movimiento);

        assertThat(mvc.get().uri("/api/movimientos/{id}", movimiento.getId()))
                .hasStatusOk()
                .bodyJson().extractingPath("$.movimiento").isEqualTo(600.00);
    }

    @Test
    void consultar_inexistente_devuelve404() {
        UUID id = UUID.randomUUID();
        given(consultarMovimientoUseCase.consultarPorId(id)).willThrow(new MovimientoNoEncontradoException());

        assertThat(mvc.get().uri("/api/movimientos/{id}", id))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson().extractingPath("$.title").isEqualTo("Recurso no encontrado");
    }

    @Test
    void consultar_conIdQueNoEsUuid_devuelve400() {
        assertThat(mvc.get().uri("/api/movimientos/{id}", "no-es-un-uuid"))
                .hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(consultarMovimientoUseCase);
    }

    private static Movimiento movimiento(String monto, String saldoInicial, String saldoDisponible) {
        return Movimiento.reconstruir(UUID.randomUUID(), "CTA-0001", FECHA, new BigDecimal(monto),
                new BigDecimal(saldoInicial), new BigDecimal(saldoDisponible));
    }

    private static String movimientoJson(String numeroCuenta, String monto) {
        return """
                {"numeroCuenta": %s, "monto": %s}
                """.formatted(numeroCuenta, monto);
    }
}
