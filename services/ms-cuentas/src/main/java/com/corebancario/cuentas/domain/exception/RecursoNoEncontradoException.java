package com.corebancario.cuentas.domain.exception;

public abstract class RecursoNoEncontradoException extends DomainException {

    protected RecursoNoEncontradoException(String message) {
        super(message);
    }
}
