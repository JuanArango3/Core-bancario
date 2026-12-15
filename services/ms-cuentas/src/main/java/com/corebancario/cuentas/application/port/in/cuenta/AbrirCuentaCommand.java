package com.corebancario.cuentas.application.port.in.cuenta;

import com.corebancario.cuentas.domain.model.TipoCuenta;

import java.math.BigDecimal;
import java.util.UUID;

public record AbrirCuentaCommand(String numeroCuenta, TipoCuenta tipo, BigDecimal saldoInicial, UUID clienteId) {
}
