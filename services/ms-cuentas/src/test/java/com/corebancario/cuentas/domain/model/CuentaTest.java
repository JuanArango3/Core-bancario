package com.corebancario.cuentas.domain.model;

import com.corebancario.cuentas.domain.exception.ReglaNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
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
}
