package com.corebancario.cuentas.application.port.in.reporte;

public interface GenerarReporteUseCase {
    ReporteMovimientosPorCliente generarReporte(GenerarReporteQuery query);
}
