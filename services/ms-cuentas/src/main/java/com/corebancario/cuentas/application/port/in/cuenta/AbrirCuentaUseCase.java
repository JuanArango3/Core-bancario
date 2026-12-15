package com.corebancario.cuentas.application.port.in.cuenta;

import com.corebancario.cuentas.domain.model.Cuenta;

public interface AbrirCuentaUseCase {

    Cuenta abrir(AbrirCuentaCommand command);
}
