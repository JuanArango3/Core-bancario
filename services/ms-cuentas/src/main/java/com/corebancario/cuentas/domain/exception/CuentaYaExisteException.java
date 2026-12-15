package com.corebancario.cuentas.domain.exception;

public class CuentaYaExisteException extends RecursoDuplicadoException {

    public CuentaYaExisteException(String numeroCuenta) {
        super("Ya existe una cuenta con número " + numeroCuenta);
    }
}
