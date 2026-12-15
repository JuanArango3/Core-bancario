package com.corebancario.cuentas.infrastructure.adapter.in.rest.reporte;

import com.corebancario.cuentas.application.port.in.reporte.GenerarReporteUseCase;
import com.corebancario.cuentas.application.port.in.reporte.ReporteMovimientosPorCliente;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/reportes")
@RequiredArgsConstructor
class ReporteController {

    private final GenerarReporteUseCase generarReporteUseCase;

    @GetMapping
    public ReporteResponse generarReportePorCliente(
            @RequestParam("clienteId") UUID clienteId,
            @RequestParam("fecha") @Size(min = 2, max = 2) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            List<@NotNull LocalDate> fechas

            ) {
        LocalDate desde = fechas.get(0);
        LocalDate hasta = fechas.get(1);

        ReporteMovimientosPorCliente reporte = generarReporteUseCase.generarReporte(ReporteRestMapper.toQuery(clienteId, desde, hasta));
        return ReporteRestMapper.toResponse(reporte);
    }
}
