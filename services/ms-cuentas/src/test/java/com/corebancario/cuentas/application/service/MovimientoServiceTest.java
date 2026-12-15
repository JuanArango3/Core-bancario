package com.corebancario.cuentas.application.service;

import com.corebancario.cuentas.application.port.in.movimiento.RegistrarMovimientoCommand;
import com.corebancario.cuentas.application.port.out.CuentaRepositoryPort;
import com.corebancario.cuentas.application.port.out.MovimientoRepositoryPort;
import com.corebancario.cuentas.domain.exception.CuentaNoEncontradaException;
import com.corebancario.cuentas.domain.exception.MovimientoNoEncontradoException;
import com.corebancario.cuentas.domain.exception.ReglaNegocioException;
import com.corebancario.cuentas.domain.exception.SaldoNoDisponibleException;
import com.corebancario.cuentas.domain.model.Cuenta;
import com.corebancario.cuentas.domain.model.EstadoCuenta;
import com.corebancario.cuentas.domain.model.Movimiento;
import com.corebancario.cuentas.domain.model.TipoCuenta;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class MovimientoServiceTest {

    private static final UUID CLIENTE_ID = UUID.randomUUID();
    private static final Instant AHORA = Instant.parse("2026-01-15T15:30:00Z");

    @Mock
    CuentaRepositoryPort cuentaRepository;

    @Mock
    MovimientoRepositoryPort movimientoRepository;

    MovimientoService movimientoService;

    @BeforeEach
    void setUp() {
        movimientoService = new MovimientoService(cuentaRepository, movimientoRepository,
                Clock.fixed(AHORA, ZoneOffset.UTC));
    }

    @Test
    void registrar_deposito_actualizaElSaldoDeLaCuentaYGuardaElMovimiento() {
        given(cuentaRepository.buscarPorNumeroCuentaParaActualizar("CTA-0001"))
                .willReturn(cuenta("100.00", EstadoCuenta.ACTIVA));
        given(movimientoRepository.guardar(any())).willAnswer(invocation -> invocation.getArgument(0));

        Movimiento movimiento = movimientoService.registrarMovimiento(
                new RegistrarMovimientoCommand("CTA-0001", new BigDecimal("600")));

        assertThat(movimiento.getNumeroCuenta()).isEqualTo("CTA-0001");
        assertThat(movimiento.getFecha()).isEqualTo(AHORA);
        assertThat(movimiento.getSaldoInicial()).isEqualByComparingTo("100.00");
        assertThat(movimiento.getSaldoDisponible()).isEqualByComparingTo("700.00");
        verify(movimientoRepository).guardar(movimiento);

        ArgumentCaptor<Cuenta> cuentaGuardada = ArgumentCaptor.forClass(Cuenta.class);
        verify(cuentaRepository).actualizar(cuentaGuardada.capture());
        assertThat(cuentaGuardada.getValue().getSaldo()).isEqualByComparingTo("700.00");
        assertThat(cuentaGuardada.getValue().getSaldoInicial()).isEqualByComparingTo("50.00");
    }

    @Test
    void registrar_leeLaCuentaConBloqueo_nuncaConLaConsultaNormal() {
        given(cuentaRepository.buscarPorNumeroCuentaParaActualizar("CTA-0001"))
                .willReturn(cuenta("100.00", EstadoCuenta.ACTIVA));
        given(movimientoRepository.guardar(any())).willAnswer(invocation -> invocation.getArgument(0));

        movimientoService.registrarMovimiento(new RegistrarMovimientoCommand("CTA-0001", BigDecimal.TEN));

        verify(cuentaRepository).buscarPorNumeroCuentaParaActualizar("CTA-0001");
        verify(cuentaRepository, never()).buscarPorNumeroCuenta(any());
    }

    @Test
    void registrar_retiroDeTodoElSaldo_dejaLaCuentaEnCero() {
        given(cuentaRepository.buscarPorNumeroCuentaParaActualizar("CTA-0001"))
                .willReturn(cuenta("540.00", EstadoCuenta.ACTIVA));
        given(movimientoRepository.guardar(any())).willAnswer(invocation -> invocation.getArgument(0));

        Movimiento movimiento = movimientoService.registrarMovimiento(
                new RegistrarMovimientoCommand("CTA-0001", new BigDecimal("-540")));

        assertThat(movimiento.getSaldoDisponible()).isEqualByComparingTo("0.00");
    }

    @Test
    void registrar_retiroSinSaldo_alertaSaldoNoDisponibleYNoGuardaNada() {
        given(cuentaRepository.buscarPorNumeroCuentaParaActualizar("CTA-0001"))
                .willReturn(cuenta("100.00", EstadoCuenta.ACTIVA));

        assertThatThrownBy(() -> movimientoService.registrarMovimiento(
                new RegistrarMovimientoCommand("CTA-0001", new BigDecimal("-100.01"))))
                .isExactlyInstanceOf(SaldoNoDisponibleException.class)
                .hasMessage("Saldo no disponible");
        verify(cuentaRepository, never()).actualizar(any());
        verifyNoInteractions(movimientoRepository);
    }

    @Test
    void registrar_enCuentaNoActiva_fallaYNoGuardaNada() {
        given(cuentaRepository.buscarPorNumeroCuentaParaActualizar("CTA-0001"))
                .willReturn(cuenta("100.00", EstadoCuenta.INACTIVA));

        assertThatThrownBy(() -> movimientoService.registrarMovimiento(
                new RegistrarMovimientoCommand("CTA-0001", BigDecimal.TEN)))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("no está activa");
        verify(cuentaRepository, never()).actualizar(any());
        verifyNoInteractions(movimientoRepository);
    }

    /** El estado de la cuenta se comprueba antes que el saldo: el error indica la causa real. */
    @Test
    void registrar_retiroSinSaldoEnCuentaNoActiva_informaQueLaCuentaNoEstaActiva() {
        given(cuentaRepository.buscarPorNumeroCuentaParaActualizar("CTA-0001"))
                .willReturn(cuenta("100.00", EstadoCuenta.CONGELADA));

        assertThatThrownBy(() -> movimientoService.registrarMovimiento(
                new RegistrarMovimientoCommand("CTA-0001", new BigDecimal("-5000"))))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("no está activa");
    }

    @Test
    void registrar_conMontoCero_fallaYNoGuardaNada() {
        given(cuentaRepository.buscarPorNumeroCuentaParaActualizar("CTA-0001"))
                .willReturn(cuenta("100.00", EstadoCuenta.ACTIVA));

        assertThatThrownBy(() -> movimientoService.registrarMovimiento(
                new RegistrarMovimientoCommand("CTA-0001", BigDecimal.ZERO)))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("cero");
        verify(cuentaRepository, never()).actualizar(any());
        verifyNoInteractions(movimientoRepository);
    }

    @Test
    void registrar_enCuentaInexistente_fallaYNoGuardaNada() {
        given(cuentaRepository.buscarPorNumeroCuentaParaActualizar("CTA-9999"))
                .willThrow(new CuentaNoEncontradaException("CTA-9999"));

        assertThatThrownBy(() -> movimientoService.registrarMovimiento(
                new RegistrarMovimientoCommand("CTA-9999", BigDecimal.TEN)))
                .isInstanceOf(CuentaNoEncontradaException.class);
        verify(cuentaRepository, never()).actualizar(any());
        verifyNoInteractions(movimientoRepository);
    }

    @Test
    void consultarPorId_devuelveElMovimiento() {
        Movimiento movimiento = Movimiento.reconstruir(UUID.randomUUID(), "CTA-0001", AHORA, BigDecimal.TEN,
                new BigDecimal("100.00"), new BigDecimal("110.00"));
        given(movimientoRepository.consultarUltimoMovimientoPorId(movimiento.getId()))
                .willReturn(Optional.of(movimiento));

        assertThat(movimientoService.consultarPorId(movimiento.getId())).isSameAs(movimiento);
    }

    @Test
    void consultarPorId_fallaSiNoExiste() {
        UUID id = UUID.randomUUID();
        given(movimientoRepository.consultarUltimoMovimientoPorId(id)).willReturn(Optional.empty());

        assertThatThrownBy(() -> movimientoService.consultarPorId(id))
                .isInstanceOf(MovimientoNoEncontradoException.class);
    }

    /** Saldo inicial 50.00, distinto del saldo, para detectar si se confunden. */
    private static Cuenta cuenta(String saldo, EstadoCuenta estado) {
        return Cuenta.reconstruir("CTA-0001", TipoCuenta.AHORROS, new BigDecimal(saldo), new BigDecimal("50.00"),
                estado, CLIENTE_ID);
    }
}
