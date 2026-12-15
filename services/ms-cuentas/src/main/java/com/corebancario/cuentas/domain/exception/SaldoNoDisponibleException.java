package com.corebancario.cuentas.domain.exception;

public class SaldoNoDisponibleException extends ReglaNegocioException {
    public SaldoNoDisponibleException() {
        super("Saldo no disponible");
    }
}
