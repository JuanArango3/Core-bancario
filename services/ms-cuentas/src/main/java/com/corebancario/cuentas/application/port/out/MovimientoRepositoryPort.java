package com.corebancario.cuentas.application.port.out;

import com.corebancario.cuentas.domain.model.Movimiento;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MovimientoRepositoryPort {
    Movimiento guardar(Movimiento movimiento);
    Optional<Movimiento> consultarMovimientoPorId(UUID movimientoId);

    List<Movimiento> buscarPorClienteEntre(UUID clienteId, Instant desde, Instant hasta);
}
