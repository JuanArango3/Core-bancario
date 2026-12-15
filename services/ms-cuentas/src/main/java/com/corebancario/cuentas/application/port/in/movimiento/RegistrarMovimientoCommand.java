package com.corebancario.cuentas.application.port.in.movimiento;

import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;


public record RegistrarMovimientoCommand(
        String numeroCuenta,
        BigDecimal monto
) {

}
