package com.corebancario.cuentas.domain.exception;

public class MovimientoNoEncontradoException extends RecursoNoEncontradoException {
    public MovimientoNoEncontradoException() {
        super("Movimiento no encontrado");
    }
}
