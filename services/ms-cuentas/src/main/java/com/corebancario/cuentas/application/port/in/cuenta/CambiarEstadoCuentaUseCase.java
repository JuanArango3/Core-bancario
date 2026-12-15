package com.corebancario.cuentas.application.port.in.cuenta;

import com.corebancario.cuentas.domain.model.Cuenta;
import com.corebancario.cuentas.domain.model.EstadoCuenta;

public interface CambiarEstadoCuentaUseCase {
    Cuenta cambiarEstado(String numeroCuenta, EstadoCuenta nuevoEstado);
}
