package com.corebancario.cuentas.application.service;

import com.corebancario.cuentas.application.port.in.reporte.CuentaConMovimientos;
import com.corebancario.cuentas.application.port.in.reporte.GenerarReporteQuery;
import com.corebancario.cuentas.application.port.in.reporte.ReporteMovimientosPorCliente;
import com.corebancario.cuentas.application.port.out.ClienteReferenciaRepositoryPort;
import com.corebancario.cuentas.application.port.out.CuentaRepositoryPort;
import com.corebancario.cuentas.application.port.out.MovimientoRepositoryPort;
import com.corebancario.cuentas.domain.exception.ClienteNoEncontradoException;
import com.corebancario.cuentas.domain.model.ClienteReferencia;
import com.corebancario.cuentas.domain.model.Cuenta;
import com.corebancario.cuentas.domain.model.EstadoCliente;
import com.corebancario.cuentas.domain.model.EstadoCuenta;
import com.corebancario.cuentas.domain.model.Movimiento;
import com.corebancario.cuentas.domain.model.TipoCuenta;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class ReporteServiceTest {

    private static final UUID CLIENTE_ID = UUID.randomUUID();
    private static final LocalDate DESDE = LocalDate.of(2026, 1, 10);
    private static final LocalDate HASTA = LocalDate.of(2026, 2, 10);
    private static final GenerarReporteQuery QUERY = new GenerarReporteQuery(CLIENTE_ID, DESDE, HASTA);

    @Mock
    ClienteReferenciaRepositoryPort clienteRepository;

    @Mock
    CuentaRepositoryPort cuentaRepository;

    @Mock
    MovimientoRepositoryPort movimientoRepository;

    ReporteService reporteService;

    @BeforeEach
    void setUp() {
        // Zona distinta de UTC (UTC-5), para detectar si los límites del día se calculan en la zona equivocada
        Clock reloj = Clock.fixed(Instant.parse("2026-03-01T12:00:00Z"), ZoneId.of("America/Bogota"));
        reporteService = new ReporteService(clienteRepository, cuentaRepository, movimientoRepository, reloj);
    }

    @Test
    void agrupaLosMovimientosEnSuCuentaYConservaElOrden() {
        Movimiento reciente = movimiento("CTA-0001", "2026-02-01T10:00:00Z");
        Movimiento deOtraCuenta = movimiento("CTA-0002", "2026-01-20T10:00:00Z");
        Movimiento antiguo = movimiento("CTA-0001", "2026-01-15T10:00:00Z");
        given(clienteRepository.buscarPorClienteId(CLIENTE_ID)).willReturn(Optional.of(cliente(EstadoCliente.ACTIVO)));
        given(cuentaRepository.buscarPorClienteId(CLIENTE_ID)).willReturn(List.of(cuenta("CTA-0001"), cuenta("CTA-0002")));
        given(movimientoRepository.buscarPorClienteEntre(any(), any(), any()))
                .willReturn(List.of(reciente, deOtraCuenta, antiguo));

        ReporteMovimientosPorCliente reporte = reporteService.generarReporte(QUERY);

        assertThat(reporte.cliente().getNombre()).isEqualTo("Nombre Prueba");
        assertThat(reporte.desde()).isEqualTo(DESDE);
        assertThat(reporte.hasta()).isEqualTo(HASTA);
        assertThat(reporte.cuentas()).extracting(c -> c.cuenta().getNumeroCuenta())
                .containsExactly("CTA-0001", "CTA-0002");
        assertThat(reporte.cuentas().get(0).movimientos()).containsExactly(reciente, antiguo);
        assertThat(reporte.cuentas().get(1).movimientos()).containsExactly(deOtraCuenta);
    }

    @Test
    void incluyeLasCuentasSinMovimientosEnElRango() {
        given(clienteRepository.buscarPorClienteId(CLIENTE_ID)).willReturn(Optional.of(cliente(EstadoCliente.ACTIVO)));
        given(cuentaRepository.buscarPorClienteId(CLIENTE_ID)).willReturn(List.of(cuenta("CTA-0001")));
        given(movimientoRepository.buscarPorClienteEntre(any(), any(), any())).willReturn(List.of());

        assertThat(reporteService.generarReporte(QUERY).cuentas())
                .singleElement()
                .extracting(CuentaConMovimientos::movimientos).asInstanceOf(InstanceOfAssertFactories.LIST)
                .isEmpty();
    }

    /** El rango incluye completos el primer y el último día, en la zona del negocio: de 00:00 a 00:00 del día siguiente. */
    @Test
    void consultaDesdeElInicioDelPrimerDiaHastaElFinDelUltimo_enLaZonaDelNegocio() {
        given(clienteRepository.buscarPorClienteId(CLIENTE_ID)).willReturn(Optional.of(cliente(EstadoCliente.ACTIVO)));

        reporteService.generarReporte(QUERY);

        verify(movimientoRepository).buscarPorClienteEntre(CLIENTE_ID,
                Instant.parse("2026-01-10T05:00:00Z"), Instant.parse("2026-02-11T05:00:00Z"));
    }

    @Test
    void clienteSinCuentas_devuelveElReporteVacio() {
        given(clienteRepository.buscarPorClienteId(CLIENTE_ID)).willReturn(Optional.of(cliente(EstadoCliente.ACTIVO)));

        assertThat(reporteService.generarReporte(QUERY).cuentas()).isEmpty();
    }

    /** La eliminación de un cliente es lógica: sus cuentas y movimientos se tienen que poder seguir consultando. */
    @Test
    void clienteEliminado_tambienTieneReporte() {
        given(clienteRepository.buscarPorClienteId(CLIENTE_ID)).willReturn(Optional.of(cliente(EstadoCliente.ELIMINADO)));
        given(cuentaRepository.buscarPorClienteId(CLIENTE_ID)).willReturn(List.of(cuenta("CTA-0001")));

        assertThat(reporteService.generarReporte(QUERY).cuentas()).hasSize(1);
    }

    @Test
    void clienteInexistente_fallaSinConsultarCuentasNiMovimientos() {
        given(clienteRepository.buscarPorClienteId(CLIENTE_ID)).willReturn(Optional.empty());

        assertThatThrownBy(() -> reporteService.generarReporte(QUERY))
                .isInstanceOf(ClienteNoEncontradoException.class)
                .hasMessage("Cliente no encontrado: " + CLIENTE_ID);
        verifyNoInteractions(cuentaRepository, movimientoRepository);
    }

    private static ClienteReferencia cliente(EstadoCliente estado) {
        return ClienteReferencia.reconstruir(CLIENTE_ID, "Nombre Prueba", estado);
    }

    private static Cuenta cuenta(String numeroCuenta) {
        return Cuenta.reconstruir(numeroCuenta, TipoCuenta.AHORROS, new BigDecimal("110.00"), new BigDecimal("100.00"),
                EstadoCuenta.ACTIVA, CLIENTE_ID);
    }

    private static Movimiento movimiento(String numeroCuenta, String fecha) {
        return Movimiento.reconstruir(UUID.randomUUID(), numeroCuenta, Instant.parse(fecha), new BigDecimal("10.00"),
                new BigDecimal("100.00"), new BigDecimal("110.00"));
    }
}
