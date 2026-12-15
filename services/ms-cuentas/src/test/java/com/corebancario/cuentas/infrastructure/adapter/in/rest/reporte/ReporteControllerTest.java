package com.corebancario.cuentas.infrastructure.adapter.in.rest.reporte;

import com.corebancario.cuentas.application.port.in.reporte.CuentaConMovimientos;
import com.corebancario.cuentas.application.port.in.reporte.GenerarReporteQuery;
import com.corebancario.cuentas.application.port.in.reporte.GenerarReporteUseCase;
import com.corebancario.cuentas.application.port.in.reporte.ReporteMovimientosPorCliente;
import com.corebancario.cuentas.domain.exception.ClienteNoEncontradoException;
import com.corebancario.cuentas.domain.model.ClienteReferencia;
import com.corebancario.cuentas.domain.model.Cuenta;
import com.corebancario.cuentas.domain.model.EstadoCliente;
import com.corebancario.cuentas.domain.model.EstadoCuenta;
import com.corebancario.cuentas.domain.model.Movimiento;
import com.corebancario.cuentas.domain.model.TipoCuenta;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/** Test de slice: solo levanta la capa web; el caso de uso es un mock. No necesita Docker. */
@WebMvcTest(ReporteController.class)
class ReporteControllerTest {

    private static final UUID CLIENTE_ID = UUID.randomUUID();
    private static final LocalDate DESDE = LocalDate.of(2026, 1, 10);
    private static final LocalDate HASTA = LocalDate.of(2026, 2, 10);

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    GenerarReporteUseCase generarReporteUseCase;

    @Test
    void devuelveElPeriodoLasCuentasYSusMovimientos() {
        UUID movimientoId = UUID.randomUUID();
        given(generarReporteUseCase.generarReporte(any())).willReturn(reporte(List.of(new CuentaConMovimientos(
                Cuenta.reconstruir("CTA-0001", TipoCuenta.AHORROS, new BigDecimal("1425.00"), new BigDecimal("2000.00"),
                        EstadoCuenta.ACTIVA, CLIENTE_ID),
                List.of(Movimiento.reconstruir(movimientoId, "CTA-0001", Instant.parse("2026-01-15T15:30:00Z"),
                        new BigDecimal("-575.00"), new BigDecimal("2000.00"), new BigDecimal("1425.00")))))));

        assertThat(mvc.get().uri("/api/reportes?clienteId={id}&fecha=2026-01-10,2026-02-10", CLIENTE_ID))
                .hasStatusOk()
                .bodyJson()
                .isStrictlyEqualTo("""
                        {
                          "nombreCliente": "Nombre Prueba",
                          "desde": "2026-01-10",
                          "hasta": "2026-02-10",
                          "cuentas": [{
                            "numeroCuenta": "CTA-0001",
                            "tipo": "AHORROS",
                            "estado": "ACTIVA",
                            "saldoInicial": 2000.00,
                            "saldo": 1425.00,
                            "movimientos": [{
                              "movimientoId": "%s",
                              "fecha": "2026-01-15T15:30:00Z",
                              "tipo": "RETIRO",
                              "monto": -575.00,
                              "saldoInicial": 2000.00,
                              "saldoDisponible": 1425.00
                            }]
                          }]
                        }
                        """.formatted(movimientoId));
        verify(generarReporteUseCase).generarReporte(new GenerarReporteQuery(CLIENTE_ID, DESDE, HASTA));
    }

    /** {@code fecha=a,b} y {@code fecha=a&fecha=b} son equivalentes. */
    @Test
    void admiteElRangoComoParametroRepetido() {
        given(generarReporteUseCase.generarReporte(any())).willReturn(reporte(List.of()));

        assertThat(mvc.get().uri("/api/reportes?clienteId={id}&fecha=2026-01-10&fecha=2026-02-10", CLIENTE_ID))
                .hasStatusOk();
        verify(generarReporteUseCase).generarReporte(new GenerarReporteQuery(CLIENTE_ID, DESDE, HASTA));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",                                        // sin el parámetro
            "&fecha=",
            "&fecha=2026-01-10",                       // falta una fecha
            "&fecha=2026-01-10,",
            "&fecha=2026-01-10,2026-01-11,2026-01-12", // sobra una fecha
            "&fecha=2026-01-10,no-es-fecha",
            "&fecha=2026-02-30,2026-03-10"             // fecha que no existe
    })
    void conRangoInvalido_devuelve400SinLlamarAlCasoDeUso(String fecha) {
        assertThat(mvc.get().uri("/api/reportes?clienteId=" + CLIENTE_ID + fecha))
                .hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(generarReporteUseCase);
    }

    /**
     * Solo se admite el formato ISO. Sin él, Spring usa el formato corto del idioma de la petición, y las mismas
     * fechas significan períodos distintos: 10/1/26 es el 10 de enero en "es-ES" y el 1 de octubre en "en-US".
     */
    @ParameterizedTest
    @ValueSource(strings = {"es-ES", "en-US"})
    void conFechasEnFormatoLocal_devuelve400EnCualquierIdioma(String idioma) {
        assertThat(mvc.get().uri("/api/reportes?clienteId={id}&fecha=10/1/26,10/2/26", CLIENTE_ID)
                .header(HttpHeaders.ACCEPT_LANGUAGE, idioma))
                .hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(generarReporteUseCase);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "&clienteId=no-es-un-uuid"})
    void sinClienteValido_devuelve400(String clienteId) {
        assertThat(mvc.get().uri("/api/reportes?fecha=2026-01-10,2026-02-10" + clienteId))
                .hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(generarReporteUseCase);
    }

    @Test
    void conRangoInvertido_devuelve422() {
        assertThat(mvc.get().uri("/api/reportes?clienteId={id}&fecha=2026-02-10,2026-01-10", CLIENTE_ID))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson().extractingPath("$.detail").asString().contains("no puede ser anterior");
    }

    @Test
    void conRangoMayorAUnAnio_devuelve422() {
        assertThat(mvc.get().uri("/api/reportes?clienteId={id}&fecha=2025-01-10,2026-01-11", CLIENTE_ID))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson().extractingPath("$.detail").asString().contains("mayor a un año");
    }

    @Test
    void clienteInexistente_devuelve404() {
        given(generarReporteUseCase.generarReporte(any())).willThrow(new ClienteNoEncontradoException(CLIENTE_ID));

        assertThat(mvc.get().uri("/api/reportes?clienteId={id}&fecha=2026-01-10,2026-02-10", CLIENTE_ID))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson().extractingPath("$.detail").isEqualTo("Cliente no encontrado: " + CLIENTE_ID);
    }

    private static ReporteMovimientosPorCliente reporte(List<CuentaConMovimientos> cuentas) {
        return new ReporteMovimientosPorCliente(
                ClienteReferencia.reconstruir(CLIENTE_ID, "Nombre Prueba", EstadoCliente.ACTIVO), DESDE, HASTA, cuentas);
    }
}
