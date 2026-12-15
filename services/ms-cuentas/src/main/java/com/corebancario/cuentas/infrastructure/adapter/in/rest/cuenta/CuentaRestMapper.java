package com.corebancario.cuentas.infrastructure.adapter.in.rest.cuenta;

import com.corebancario.cuentas.application.port.in.cuenta.AbrirCuentaCommand;
import com.corebancario.cuentas.domain.model.Cuenta;

final class CuentaRestMapper {

    private CuentaRestMapper() {
    }

    static AbrirCuentaCommand toAbrirCuentaCommand(AbrirCuentaRequest request) {
        return new AbrirCuentaCommand(request.numeroCuenta(), request.tipo(), request.saldoInicial(), request.clienteId());
    }

    static CuentaResponse toResponse(Cuenta cuenta) {
        return new CuentaResponse(cuenta.getNumeroCuenta(), cuenta.getTipo(), cuenta.getSaldo(), cuenta.getSaldoInicial(), cuenta.getEstado(),
                cuenta.getClienteId());
    }
}
