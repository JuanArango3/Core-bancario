package com.corebancario.cuentas.domain.exception;

public class CuentaNoEncontradaException extends RecursoNoEncontradoException {

    public CuentaNoEncontradaException(String numeroCuenta) {
        super("No existe una cuenta con número " + numeroCuenta);
    }
}
