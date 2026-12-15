package com.corebancario.cuentas.infrastructure.adapter.in.rest.reporte;

import com.corebancario.cuentas.domain.model.EstadoCuenta;
import com.corebancario.cuentas.domain.model.TipoCuenta;
import com.corebancario.cuentas.domain.model.TipoMovimiento;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ReporteResponse(
        String nombreCliente,
        LocalDate desde,
        LocalDate hasta,
        List<CuentaReporte> cuentas
) {

    record CuentaReporte(
            String numeroCuenta,
            TipoCuenta tipo,
            EstadoCuenta estado,
            BigDecimal saldoInicial,
            BigDecimal saldo,
            List<MovimientoReporte> movimientos
    ) {
    }

    record MovimientoReporte(
            UUID movimientoId,
            Instant fecha,
            TipoMovimiento tipo,
            BigDecimal monto,
            BigDecimal saldoInicial,
            BigDecimal saldoDisponible
    ) {
    }
}
