package com.corebancario.cuentas.domain.exception;

public abstract class RecursoDuplicadoException extends DomainException {

    protected RecursoDuplicadoException(String message) {
        super(message);
    }
}
