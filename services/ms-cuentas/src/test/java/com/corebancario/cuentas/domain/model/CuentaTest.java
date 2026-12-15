package com.corebancario.cuentas.domain.model;

import com.corebancario.cuentas.domain.exception.ReglaNegocioException;
import com.corebancario.cuentas.domain.exception.SaldoNoDisponibleException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CuentaTest {

    private static final UUID CLIENTE_ID = UUID.randomUUID();

    @Test
    void abrir_quedaActivaConSaldoADosDecimales() {
        Cuenta cuenta = Cuenta.abrir("CTA-0001", TipoCuenta.AHORROS, new BigDecimal("2000"), CLIENTE_ID);

        assertThat(cuenta.getNumeroCuenta()).isEqualTo("CTA-0001");
        assertThat(cuenta.getEstado()).isEqualTo(EstadoCuenta.ACTIVA);
        assertThat(cuenta.getSaldo()).isEqualTo(new BigDecimal("2000.00"));
    }

    @Test
    void abrir_rechazaSaldoInicialNegativo() {
        assertThatThrownBy(() -> Cuenta.abrir("CTA-0001", TipoCuenta.AHORROS, new BigDecimal("-0.01"), CLIENTE_ID))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("negativo");
    }

    @ParameterizedTest
    @ValueSource(strings = {"10.001", "0.125"})
    void abrir_rechazaMasDeDosDecimales(String saldo) {
        assertThatThrownBy(() -> Cuenta.abrir("CTA-0001", TipoCuenta.AHORROS, new BigDecimal(saldo), CLIENTE_ID))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("decimales");
    }

    @Test
    void abrir_aceptaCerosSobrantesEnLosDecimales() {
        Cuenta cuenta = Cuenta.abrir("CTA-0001", TipoCuenta.CORRIENTE, new BigDecimal("100.500"), CLIENTE_ID);

        assertThat(cuenta.getSaldo()).isEqualTo(new BigDecimal("100.50"));
    }

    @Test
    void abrir_requiereCliente() {
        assertThatThrownBy(() -> Cuenta.abrir("CTA-0001", TipoCuenta.AHORROS, BigDecimal.TEN, null))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void abrir_rechazaSaldoInicialNulo() {
        assertThatThrownBy(() -> Cuenta.abrir("CTA-0001", TipoCuenta.AHORROS, null, CLIENTE_ID))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("obligatorio");
    }

    @Test
    void abrir_aceptaSaldoInicialCero() {
        Cuenta cuenta = Cuenta.abrir("CTA-0001", TipoCuenta.AHORROS, BigDecimal.ZERO, CLIENTE_ID);

        assertThat(cuenta.getSaldo()).isEqualTo(new BigDecimal("0.00"));
        assertThat(cuenta.getSaldoInicial()).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void aplicarMovimiento_deposito_sumaAlSaldoSinTocarElSaldoInicial() {
        Cuenta cuenta = cuentaConSaldo("100.00");

        Cuenta actualizada = cuenta.aplicarMovimiento(new BigDecimal("600"));

        assertThat(actualizada.getSaldo()).isEqualTo(new BigDecimal("700.00"));
        assertThat(actualizada.getSaldoInicial()).isEqualTo(new BigDecimal("50.00"));
        assertThat(actualizada)
                .usingRecursiveComparison()
                .ignoringFields("saldo")
                .isEqualTo(cuenta);
    }

    @Test
    void aplicarMovimiento_noModificaLaCuentaOriginal() {
        Cuenta cuenta = cuentaConSaldo("100.00");

        cuenta.aplicarMovimiento(new BigDecimal("600"));

        assertThat(cuenta.getSaldo()).isEqualTo(new BigDecimal("100.00"));
    }

    @Test
    void aplicarMovimiento_retiro_restaDelSaldo() {
        Cuenta actualizada = cuentaConSaldo("2000.00").aplicarMovimiento(new BigDecimal("-575"));

        assertThat(actualizada.getSaldo()).isEqualTo(new BigDecimal("1425.00"));
    }

    @Test
    void aplicarMovimiento_retiroDeTodoElSaldo_dejaLaCuentaEnCero() {
        Cuenta actualizada = cuentaConSaldo("540.00").aplicarMovimiento(new BigDecimal("-540"));

        assertThat(actualizada.getSaldo()).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void aplicarMovimiento_retiroMayorAlSaldo_alertaSaldoNoDisponible() {
        Cuenta cuenta = cuentaConSaldo("100.00");

        assertThatThrownBy(() -> cuenta.aplicarMovimiento(new BigDecimal("-100.01")))
                .isExactlyInstanceOf(SaldoNoDisponibleException.class)
                .hasMessage("Saldo no disponible");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.00", "-0"})
    void aplicarMovimiento_rechazaMontoCero(String monto) {
        Cuenta cuenta = cuentaConSaldo("100.00");

        assertThatThrownBy(() -> cuenta.aplicarMovimiento(new BigDecimal(monto)))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("cero");
    }

    @Test
    void aplicarMovimiento_rechazaMontoNulo() {
        Cuenta cuenta = cuentaConSaldo("100.00");

        assertThatThrownBy(() -> cuenta.aplicarMovimiento(null))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("obligatorio");
    }

    @ParameterizedTest
    @ValueSource(strings = {"10.001", "-0.125"})
    void aplicarMovimiento_rechazaMasDeDosDecimales(String monto) {
        Cuenta cuenta = cuentaConSaldo("100.00");

        assertThatThrownBy(() -> cuenta.aplicarMovimiento(new BigDecimal(monto)))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("decimales");
    }

    @ParameterizedTest
    @EnumSource(value = EstadoCuenta.class, names = "ACTIVA", mode = EnumSource.Mode.EXCLUDE)
    void aplicarMovimiento_rechazaCuentasNoActivas(EstadoCuenta estado) {
        Cuenta cuenta = Cuenta.reconstruir("CTA-0001", TipoCuenta.AHORROS, new BigDecimal("100.00"),
                new BigDecimal("50.00"), estado, CLIENTE_ID);

        assertThatThrownBy(() -> cuenta.aplicarMovimiento(new BigDecimal("10")))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("no está activa");
    }

    /** Cuenta activa con saldo inicial 50.00. */
    private static Cuenta cuentaConSaldo(String saldo) {
        return Cuenta.reconstruir("CTA-0001", TipoCuenta.AHORROS, new BigDecimal(saldo), new BigDecimal("50.00"),
                EstadoCuenta.ACTIVA, CLIENTE_ID);
    }
}
