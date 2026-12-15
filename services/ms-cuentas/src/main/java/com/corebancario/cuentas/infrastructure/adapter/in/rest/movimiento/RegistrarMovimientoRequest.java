package com.corebancario.cuentas.infrastructure.adapter.in.rest.movimiento;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * @param monto con signo: positivo es un depósito, negativo un retiro
 */
public record RegistrarMovimientoRequest(
        @NotBlank @Size(max = 20) String numeroCuenta,
        @NotNull @Digits(integer = 17, fraction = 2) BigDecimal monto) {
}
