package com.corebancario.cuentas.domain.model;

import com.corebancario.cuentas.domain.exception.ReglaNegocioException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Las reglas del monto y del saldo se prueban en {@link CuentaTest}: las aplica {@link Cuenta#aplicarMovimiento}. */
class MovimientoTest {

    private static final Instant AHORA = Instant.parse("2026-01-15T15:30:00Z");
    private static final Clock RELOJ = Clock.fixed(AHORA, ZoneOffset.UTC);

    @Test
    void registrar_deposito_tomaLosSaldosDeLaCuentaYLaFechaDelReloj() {
        Cuenta antes = cuenta("CTA-0001", "100.00");

        Movimiento movimiento = Movimiento.registrar(antes, antes.aplicarMovimiento(new BigDecimal("600")), RELOJ);

        assertThat(movimiento.getId()).isNotNull();
        assertThat(movimiento.getNumeroCuenta()).isEqualTo("CTA-0001");
        assertThat(movimiento.getFecha()).isEqualTo(AHORA);
        assertThat(movimiento.getTipo()).isEqualTo(TipoMovimiento.DEPOSITO);
        assertThat(movimiento.getMovimiento()).isEqualTo(new BigDecimal("600.00"));
        assertThat(movimiento.getSaldoInicial()).isEqualTo(new BigDecimal("100.00"));
        assertThat(movimiento.getSaldoDisponible()).isEqualTo(new BigDecimal("700.00"));
    }

    @Test
    void registrar_retiro_guardaElMontoNegativo() {
        Cuenta antes = cuenta("CTA-0001", "2000.00");

        Movimiento movimiento = Movimiento.registrar(antes, antes.aplicarMovimiento(new BigDecimal("-575")), RELOJ);

        assertThat(movimiento.getTipo()).isEqualTo(TipoMovimiento.RETIRO);
        assertThat(movimiento.getMovimiento()).isEqualTo(new BigDecimal("-575.00"));
        assertThat(movimiento.getSaldoDisponible()).isEqualTo(new BigDecimal("1425.00"));
    }

    @Test
    void registrar_rechazaUnMovimientoQueNoCambiaElSaldo() {
        Cuenta cuenta = cuenta("CTA-0001", "100.00");

        assertThatThrownBy(() -> Movimiento.registrar(cuenta, cuenta, RELOJ))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("cero");
    }

    @Test
    void registrar_rechazaCuentasDistintas() {
        assertThatThrownBy(() -> Movimiento.registrar(cuenta("CTA-0001", "100.00"), cuenta("CTA-0002", "200.00"), RELOJ))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void registrar_asignaUnIdDistintoACadaMovimiento() {
        Cuenta antes = cuenta("CTA-0001", "10.00");
        Cuenta despues = antes.aplicarMovimiento(BigDecimal.ONE);

        assertThat(Movimiento.registrar(antes, despues, RELOJ).getId())
                .isNotEqualTo(Movimiento.registrar(antes, despues, RELOJ).getId());
    }

    private static Cuenta cuenta(String numeroCuenta, String saldo) {
        return Cuenta.reconstruir(numeroCuenta, TipoCuenta.AHORROS, new BigDecimal(saldo), new BigDecimal(saldo),
                EstadoCuenta.ACTIVA, UUID.randomUUID());
    }
}
