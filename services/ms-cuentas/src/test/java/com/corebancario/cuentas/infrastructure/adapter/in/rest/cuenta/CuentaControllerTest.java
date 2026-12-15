package com.corebancario.cuentas.infrastructure.adapter.in.rest.cuenta;

import com.corebancario.cuentas.application.port.in.cuenta.AbrirCuentaUseCase;
import com.corebancario.cuentas.application.port.in.cuenta.CambiarEstadoCuentaUseCase;
import com.corebancario.cuentas.application.port.in.cuenta.ConsultarCuentaUseCase;
import com.corebancario.cuentas.application.port.out.ClientesNoDisponibleException;
import com.corebancario.cuentas.domain.exception.CuentaNoEncontradaException;
import com.corebancario.cuentas.domain.exception.ReglaNegocioException;
import com.corebancario.cuentas.domain.model.Cuenta;
import com.corebancario.cuentas.domain.model.EstadoCuenta;
import com.corebancario.cuentas.domain.model.TipoCuenta;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

/** Test de slice: solo levanta la capa web; los casos de uso son mocks. No necesita Docker. */
@WebMvcTest(CuentaController.class)
class CuentaControllerTest {

    private static final UUID CLIENTE_ID = UUID.randomUUID();

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    AbrirCuentaUseCase abrirCuentaUseCase;

    @MockitoBean
    ConsultarCuentaUseCase consultarCuentaUseCase;

    @MockitoBean
    CambiarEstadoCuentaUseCase cambiarEstadoCuentaUseCase;

    @Test
    void abrir_devuelve201ConLocation() {
        BigDecimal saldoInicial = new BigDecimal("2000.00");
        given(abrirCuentaUseCase.abrir(any())).willReturn(Cuenta.reconstruir("CTA-0001", TipoCuenta.AHORROS,
                saldoInicial, saldoInicial, EstadoCuenta.ACTIVA, CLIENTE_ID));

        assertThat(mvc.post().uri("/api/cuentas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuentaJson("2000")))
                .hasStatus(HttpStatus.CREATED)
                .hasHeader(HttpHeaders.LOCATION, "http://localhost/api/cuentas/CTA-0001")
                .bodyJson().extractingPath("$.saldo").isEqualTo(2000.00);
    }

    @Test
    void abrir_conSaldoNegativo_devuelve400() {
        assertThat(mvc.post().uri("/api/cuentas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuentaJson("-5")))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void abrir_queIncumpleReglaDeNegocio_devuelve422() {
        given(abrirCuentaUseCase.abrir(any())).willThrow(new ReglaNegocioException("regla incumplida"));

        assertThat(mvc.post().uri("/api/cuentas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuentaJson("10")))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson().extractingPath("$.detail").isEqualTo("regla incumplida");
    }

    @Test
    void abrir_conMsClientesNoDisponible_devuelve503SinDetallesInternos() {
        given(abrirCuentaUseCase.abrir(any()))
                .willThrow(new ClientesNoDisponibleException("Connection refused: http://ms-clientes:8081"));

        assertThat(mvc.post().uri("/api/cuentas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuentaJson("10")))
                .hasStatus(HttpStatus.SERVICE_UNAVAILABLE)
                .bodyJson()
                .extractingPath("$.detail").asString()
                .contains("no está disponible")
                .doesNotContain("ms-clientes:8081");
    }

    @Test
    void consultar_inexistente_devuelve404ComoProblemDetail() {
        given(consultarCuentaUseCase.consultarPorNumeroCuenta("CTA-9999"))
                .willThrow(new CuentaNoEncontradaException("CTA-9999"));

        assertThat(mvc.get().uri("/api/cuentas/{numeroCuenta}", "CTA-9999"))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson().extractingPath("$.title").isEqualTo("Recurso no encontrado");
    }

    private static String cuentaJson(String saldoInicial) {
        return """
                {"numeroCuenta": "CTA-0001", "tipo": "AHORROS", "saldoInicial": %s, "clienteId": "%s"}
                """.formatted(saldoInicial, CLIENTE_ID);
    }
}
