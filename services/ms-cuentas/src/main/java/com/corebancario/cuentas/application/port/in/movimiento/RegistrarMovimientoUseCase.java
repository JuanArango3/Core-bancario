package com.corebancario.cuentas.application.port.in.movimiento;

import com.corebancario.cuentas.domain.model.Movimiento;

public interface RegistrarMovimientoUseCase {
    Movimiento registrarMovimiento(RegistrarMovimientoCommand command);
}
