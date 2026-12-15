package com.corebancario.cuentas.application.port.out;

import com.corebancario.cuentas.domain.model.Movimiento;

import java.util.Optional;
import java.util.UUID;

public interface MovimientoRepositoryPort {
    Movimiento guardar(Movimiento movimiento);
    Optional<Movimiento> consultarUltimoMovimientoPorId(UUID movimientoId);
}
