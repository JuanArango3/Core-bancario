package com.corebancario.cuentas.application.port.in.cuenta;

import com.corebancario.cuentas.domain.model.Cuenta;

public interface ConsultarCuentaUseCase {

    Cuenta consultarPorNumeroCuenta(String numeroCuenta);
}
