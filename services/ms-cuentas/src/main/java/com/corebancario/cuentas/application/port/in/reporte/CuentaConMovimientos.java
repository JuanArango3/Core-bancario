package com.corebancario.cuentas.application.port.in.reporte;

import com.corebancario.cuentas.domain.model.Cuenta;
import com.corebancario.cuentas.domain.model.Movimiento;

import java.util.List;

public record CuentaConMovimientos(
        Cuenta cuenta,
        List<Movimiento> movimientos
) {
}
