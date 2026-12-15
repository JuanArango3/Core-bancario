package com.corebancario.cuentas.application.port.in.movimiento;

import com.corebancario.cuentas.domain.model.Movimiento;

import java.util.UUID;

public interface ConsultarMovimientoUseCase {
    Movimiento consultarPorId(UUID id);
}
