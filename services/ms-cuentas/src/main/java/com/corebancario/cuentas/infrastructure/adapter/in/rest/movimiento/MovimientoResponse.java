package com.corebancario.cuentas.infrastructure.adapter.in.rest.movimiento;

import com.corebancario.cuentas.domain.model.TipoMovimiento;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record MovimientoResponse(
        UUID movimientoId,
        String numeroCuenta,
        Instant fecha,
        TipoMovimiento tipo,
        BigDecimal movimiento,
        BigDecimal saldoInicial,
        BigDecimal saldoDisponible
) {
}
