package com.corebancario.cuentas.infrastructure.adapter.in.rest.movimiento;

import com.corebancario.cuentas.application.port.in.movimiento.RegistrarMovimientoCommand;
import com.corebancario.cuentas.domain.model.Movimiento;

final class MovimientoRestMapper {

    private MovimientoRestMapper() {
    }

    static RegistrarMovimientoCommand toRegistrarMovimientoCommand(RegistrarMovimientoRequest request) {
        return new RegistrarMovimientoCommand(request.numeroCuenta(), request.monto());
    }

    static MovimientoResponse toResponse(Movimiento movimiento) {
        return new MovimientoResponse(
                movimiento.getId(),
                movimiento.getNumeroCuenta(),
                movimiento.getFecha(),
                movimiento.getTipo(),
                movimiento.getMovimiento(),
                movimiento.getSaldoInicial(),
                movimiento.getSaldoDisponible()
        );
    }
}
