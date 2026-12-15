package com.corebancario.cuentas.infrastructure.adapter.in.rest.cuenta;

import com.corebancario.cuentas.domain.model.EstadoCuenta;
import com.corebancario.cuentas.domain.model.TipoCuenta;

import java.math.BigDecimal;
import java.util.UUID;

public record CuentaResponse(
        String numeroCuenta,
        TipoCuenta tipo,
        BigDecimal saldo,
        BigDecimal saldoInicial,
        EstadoCuenta estado,
        UUID clienteId) {
}
