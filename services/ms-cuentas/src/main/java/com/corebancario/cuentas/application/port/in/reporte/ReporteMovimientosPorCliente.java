package com.corebancario.cuentas.application.port.in.reporte;

import com.corebancario.cuentas.domain.model.ClienteReferencia;

import java.time.LocalDate;
import java.util.List;

public record ReporteMovimientosPorCliente(
        ClienteReferencia cliente,
        LocalDate desde,
        LocalDate hasta,
        List<CuentaConMovimientos> cuentas
) {
}
