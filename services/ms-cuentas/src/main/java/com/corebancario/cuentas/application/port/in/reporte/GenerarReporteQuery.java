package com.corebancario.cuentas.application.port.in.reporte;

import com.corebancario.cuentas.domain.exception.ReglaNegocioException;

import java.time.LocalDate;
import java.util.UUID;

public record GenerarReporteQuery(
        UUID clienteId,
        LocalDate desde,
        LocalDate hasta
) {
    public GenerarReporteQuery {
        if (hasta.isBefore(desde)) {
            throw new ReglaNegocioException("La fecha 'hasta' no puede ser anterior a la fecha 'desde'");
        }
        if (hasta.isAfter(desde.plusYears(1))) {
            throw new ReglaNegocioException("El rango de fechas no puede ser mayor a un año");
        }
    }
}
