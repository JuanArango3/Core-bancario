package com.corebancario.clientes.domain.exception;

public class ClienteYaExisteException extends RecursoDuplicadoException {

    public ClienteYaExisteException(String identificacion) {
        super("Ya existe un cliente con identificación " + identificacion);
    }
}
