package com.corebancario.cuentas.infrastructure.adapter.in.rest.cuenta;

import com.corebancario.cuentas.domain.model.TipoCuenta;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record AbrirCuentaRequest(
        @NotBlank @Size(max = 20) String numeroCuenta,
        @NotNull TipoCuenta tipo,
        @NotNull @PositiveOrZero @Digits(integer = 17, fraction = 2) BigDecimal saldoInicial,
        @NotNull UUID clienteId) {
}
