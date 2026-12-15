package com.corebancario.cuentas.application.service;

import com.corebancario.cuentas.application.port.in.reporte.CuentaConMovimientos;
import com.corebancario.cuentas.application.port.in.reporte.GenerarReporteQuery;
import com.corebancario.cuentas.application.port.in.reporte.GenerarReporteUseCase;
import com.corebancario.cuentas.application.port.in.reporte.ReporteMovimientosPorCliente;
import com.corebancario.cuentas.application.port.out.ClienteReferenciaRepositoryPort;
import com.corebancario.cuentas.application.port.out.CuentaRepositoryPort;
import com.corebancario.cuentas.application.port.out.MovimientoRepositoryPort;
import com.corebancario.cuentas.domain.exception.ClienteNoEncontradoException;
import com.corebancario.cuentas.domain.model.ClienteReferencia;
import com.corebancario.cuentas.domain.model.Movimiento;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class ReporteService implements GenerarReporteUseCase {

    private final ClienteReferenciaRepositoryPort clienteReferenciaRepository;
    private final CuentaRepositoryPort cuentaRepositoryPort;
    private final MovimientoRepositoryPort movimientoRepositoryPort;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ReporteMovimientosPorCliente generarReporte(GenerarReporteQuery query) {

        ClienteReferencia cliente = clienteReferenciaRepository.buscarPorClienteId(query.clienteId())
                .orElseThrow(() -> new ClienteNoEncontradoException(query.clienteId()));

        Instant desde = query.desde().atStartOfDay(clock.getZone()).toInstant();
        Instant hastaExclusivo = query.hasta()
                .plusDays(1).
                atStartOfDay(clock.getZone())
                .toInstant();

        Map<String, List<Movimiento>> porCuenta = movimientoRepositoryPort
                .buscarPorClienteEntre(cliente.getClienteId(), desde, hastaExclusivo).stream()
                .collect(Collectors.groupingBy(Movimiento::getNumeroCuenta));

        List<CuentaConMovimientos> detalle = cuentaRepositoryPort.buscarPorClienteId(cliente.getClienteId()).stream()
                .map(cuenta -> new CuentaConMovimientos(cuenta, porCuenta.getOrDefault(cuenta.getNumeroCuenta(), List.of())))
                .toList();

        return new ReporteMovimientosPorCliente(cliente, query.desde(), query.hasta(), detalle);
    }
}
