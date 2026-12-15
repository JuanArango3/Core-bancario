package com.corebancario.cuentas.infrastructure.adapter.in.rest.reporte;

import com.corebancario.cuentas.application.port.in.reporte.CuentaConMovimientos;
import com.corebancario.cuentas.application.port.in.reporte.GenerarReporteQuery;
import com.corebancario.cuentas.application.port.in.reporte.ReporteMovimientosPorCliente;
import com.corebancario.cuentas.domain.model.Cuenta;
import com.corebancario.cuentas.domain.model.Movimiento;
import com.corebancario.cuentas.infrastructure.adapter.in.rest.reporte.ReporteResponse.CuentaReporte;
import com.corebancario.cuentas.infrastructure.adapter.in.rest.reporte.ReporteResponse.MovimientoReporte;

import java.time.LocalDate;
import java.util.UUID;

final class ReporteRestMapper {

    private ReporteRestMapper() {
    }

    static GenerarReporteQuery toQuery(UUID clienteId, LocalDate desde, LocalDate hasta) {
        return new GenerarReporteQuery(clienteId, desde, hasta);
    }

    static ReporteResponse toResponse(ReporteMovimientosPorCliente reporte) {
        return new ReporteResponse(
                reporte.cliente().getNombre(),
                reporte.desde(),
                reporte.hasta(),
                reporte.cuentas().stream().map(ReporteRestMapper::toCuentaReporte).toList()
        );
    }

    private static CuentaReporte toCuentaReporte(CuentaConMovimientos cuentaConMovimientos) {
        Cuenta cuenta = cuentaConMovimientos.cuenta();
        return new CuentaReporte(
                cuenta.getNumeroCuenta(),
                cuenta.getTipo(),
                cuenta.getEstado(),
                cuenta.getSaldoInicial(),
                cuenta.getSaldo(),
                cuentaConMovimientos.movimientos().stream().map(ReporteRestMapper::toMovimientoReporte).toList()
        );
    }

    private static MovimientoReporte toMovimientoReporte(Movimiento movimiento) {
        return new MovimientoReporte(
                movimiento.getId(),
                movimiento.getFecha(),
                movimiento.getTipo(),
                movimiento.getMovimiento(),
                movimiento.getSaldoInicial(),
                movimiento.getSaldoDisponible()
        );
    }
}
